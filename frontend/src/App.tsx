import React, { useEffect, useMemo, useRef, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';

import type { DeviceDto, ReminderSlotDto, ReminderStateDto } from './api/client';
import {
  fetchAppConfig,
  fetchReminderState,
  registerDevice,
  registerSubscription,
  removeSubscription,
  setSlotCompleted,
  setSlotTime,
  triggerTestNotification,
  updateDeviceTimeZone,
} from './api/reminders';
import { buildTimeOptions } from './utils/timeOptions';

type SlotTimePayload = { slotIndex: number; time: string | null };
type SlotCompletionPayload = { slotIndex: number; completed: boolean };

const SLOT_LABELS = ['1.', '2.', '3.'];

function App(): JSX.Element {
  const queryClient = useQueryClient();
  const timeOptions = useMemo(() => buildTimeOptions(), []);
  const [device, setDevice] = useState<DeviceDto | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);
  const [notificationsEnabled, setNotificationsEnabled] = useState(false);
  const [notificationBusy, setNotificationBusy] = useState(false);
  const registrationStartedRef = useRef(false);
  const lastZoneRef = useRef<string | null>(null);

  const configQuery = useQuery({
    queryKey: ['app-config'],
    queryFn: fetchAppConfig,
  });

  const reminderStateQuery = useQuery({
    queryKey: ['reminder-state', device?.publicId],
    queryFn: () => fetchReminderState(device!.publicId),
    enabled: Boolean(device?.publicId),
    staleTime: 10_000,
  });

  const registerMutation = useMutation({
    mutationFn: (publicId: string | undefined) => registerDevice(publicId),
    onSuccess: ({ device: registered }) => {
      setDevice(registered);
      localStorage.setItem('medsreminder-device-id', registered.publicId);
      setError(null);
    },
    onError: (err: unknown) => setError(messageFromError(err)),
  });

  const updateTimeZoneMutation = useMutation({
    mutationFn: (zoneId: string) => updateDeviceTimeZone(device!.publicId, zoneId),
    onSuccess: (updated) => setDevice(updated),
    onError: (err: unknown) => setError(messageFromError(err)),
  });

  const slotTimeMutation = useMutation({
    mutationFn: ({ slotIndex, time }: SlotTimePayload) => setSlotTime(device!.publicId, slotIndex, time),
    onSuccess: (state) => {
      queryClient.setQueryData<ReminderStateDto>(['reminder-state', device?.publicId], state);
      setFeedback('Uhrzeit gespeichert.');
    },
    onError: (err: unknown) => setError(messageFromError(err)),
  });

  const slotCompletionMutation = useMutation({
    mutationFn: ({ slotIndex, completed }: SlotCompletionPayload) =>
      setSlotCompleted(device!.publicId, slotIndex, completed),
    onSuccess: (state) => {
      queryClient.setQueryData<ReminderStateDto>(['reminder-state', device?.publicId], state);
      setFeedback('Status aktualisiert.');
    },
    onError: (err: unknown) => setError(messageFromError(err)),
  });

  useEffect(() => {
    if (registrationStartedRef.current) {
      return;
    }
    registrationStartedRef.current = true;
    const stored = localStorage.getItem('medsreminder-device-id') ?? undefined;
    registerMutation.mutate(stored);
  }, [registerMutation]);

  useEffect(() => {
    if (!device) {
      return;
    }
    const detectedZone = Intl.DateTimeFormat().resolvedOptions().timeZone;
    if (detectedZone && detectedZone !== device.timeZoneId && detectedZone !== lastZoneRef.current) {
      lastZoneRef.current = detectedZone;
      updateTimeZoneMutation.mutate(detectedZone);
    }
  }, [device, updateTimeZoneMutation]);

  useEffect(() => {
    if (!device || !('serviceWorker' in navigator)) {
      return;
    }
    navigator.serviceWorker
      .getRegistration()
      .then((registration) => registration?.pushManager.getSubscription())
      .then((subscription) => setNotificationsEnabled(Boolean(subscription)))
      .catch(() => setNotificationsEnabled(false));
  }, [device]);

  useEffect(() => {
    if (!('serviceWorker' in navigator)) {
      return;
    }
    const handler = (event: MessageEvent) => {
      if (event.data?.type === 'notification-context') {
        const payload = event.data.payload ?? {};
        const message: string | null = payload.message ?? null;
        const context: string | null = payload.context ?? null;
        const composed = [message, context].filter(Boolean).join(' — ');
        setFeedback(composed || null);
      }
    };
    navigator.serviceWorker.addEventListener('message', handler);
    return () => navigator.serviceWorker.removeEventListener('message', handler);
  }, []);

  const reminderState = reminderStateQuery.data;

  const slots = reminderState?.slots ??
    Array.from({ length: 3 }, (_, index) => ({
      slotIndex: index + 1,
      time: null,
      active: false,
      completed: false,
      reminderDate: null,
      completedAt: null,
      reminderSentAt: null,
    } satisfies ReminderSlotDto));

  const handleTimeChange = (slotIndex: number, value: string) => {
    if (!device) {
      return;
    }
    const sanitized = value || null;
    slotTimeMutation.mutate({ slotIndex, time: sanitized });
  };

  const handleCompletionToggle = (slotIndex: number, completed: boolean) => {
    if (!device) {
      return;
    }
    slotCompletionMutation.mutate({ slotIndex, completed });
  };

  const toggleNotifications = async () => {
    if (!device) {
      return;
    }
    setFeedback(null);
    if (notificationsEnabled) {
      await disableNotifications(device);
    } else {
      await enableNotifications(device);
    }
  };

  const enableNotifications = async (currentDevice: DeviceDto) => {
    if (!('Notification' in window)) {
      setFeedback('Benachrichtigungen werden von diesem Browser nicht unterstützt.');
      return;
    }
    const config = configQuery.data;
    if (!config) {
      setFeedback('Konfiguration für Push-Benachrichtigungen fehlt.');
      return;
    }
    const permission = await Notification.requestPermission();
    if (permission !== 'granted') {
      setFeedback('Benachrichtigungen wurden im Browser blockiert.');
      return;
    }
    setNotificationBusy(true);
    try {
      const registration = await ensureServiceWorker();
      let subscription = await registration.pushManager.getSubscription();
      if (!subscription) {
        subscription = await registration.pushManager.subscribe({
          userVisibleOnly: true,
          applicationServerKey: urlBase64ToUint8Array(config.vapidPublicKey),
        });
      }
      const payload = subscription.toJSON();
      await registerSubscription(currentDevice.publicId, payload);
      setNotificationsEnabled(true);
      setFeedback('Benachrichtigungen aktiviert.');
    } catch (err) {
      setFeedback(messageFromError(err));
    } finally {
      setNotificationBusy(false);
    }
  };

  const disableNotifications = async (currentDevice: DeviceDto) => {
    setNotificationBusy(true);
    try {
      const registration = await navigator.serviceWorker.getRegistration();
      const subscription = await registration?.pushManager.getSubscription();
      if (subscription) {
        await removeSubscription(currentDevice.publicId, subscription.endpoint);
        await subscription.unsubscribe();
      }
      setNotificationsEnabled(false);
      setFeedback('Benachrichtigungen deaktiviert.');
    } catch (err) {
      setFeedback(messageFromError(err));
    } finally {
      setNotificationBusy(false);
    }
  };

  const sendTestNotification = async () => {
    if (!device) {
      return;
    }
    try {
      await triggerTestNotification(device.publicId);
      setFeedback('Testbenachrichtigung ausgelöst.');
    } catch (err) {
      setFeedback(messageFromError(err));
    }
  };

  const busy =
    registerMutation.isLoading ||
    reminderStateQuery.isLoading ||
    reminderStateQuery.isFetching ||
    configQuery.isLoading;

  return (
    <div className="app-shell">
      <h1 className="headline">
        <span>.. did I take my</span>
        <strong>MEDS?</strong>
      </h1>

      {error && (
        <div className="error-banner">
          {error}
          <button type="button" onClick={() => setError(null)} style={{ marginLeft: 12 }}>
            schließen
          </button>
        </div>
      )}

      <div className="card">
        <p>Lege bis zu drei Uhrzeiten fest und hake deine Einnahme direkt danach ab.</p>

        <div className="slots">
          {slots.map((slot, index) => {
            const displayTime = normalizeSlotTime(slot.time);
            return (
            <div key={slot.slotIndex}>
              <div className="slot-row">
                <label htmlFor={`slot-${slot.slotIndex}`}>{SLOT_LABELS[index]}</label>
                <select
                  id={`slot-${slot.slotIndex}`}
                  value={displayTime ?? ''}
                  disabled={busy}
                  onChange={(event) => handleTimeChange(slot.slotIndex, event.target.value)}
                >
                  <option value="">keine Uhrzeit</option>
                  {timeOptions.map((option) => (
                    <option key={option} value={option}>
                      {option}
                    </option>
                  ))}
                </select>
                <label style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <input
                    type="checkbox"
                    disabled={!slot.active || busy}
                    checked={slot.completed}
                    onChange={(event) => handleCompletionToggle(slot.slotIndex, event.target.checked)}
                  />
                  erledigt
                </label>
              </div>
              <div className="status-text">{renderStatus(slot, displayTime)}</div>
            </div>
          );})}
        </div>

        <div className="notification-section">
          <label style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <input
              type="checkbox"
              disabled={notificationBusy || !device}
              checked={notificationsEnabled}
              onChange={toggleNotifications}
            />
            Benachrichtigungen aktivieren
          </label>
          <button
            type="button"
            onClick={sendTestNotification}
            disabled={!notificationsEnabled || notificationBusy || !device}
          >
            Test senden
          </button>
          {feedback && <div className="feedback">{feedback}</div>}
        </div>

        <div className="footer-actions">
          <span>
            Zeitzone:&nbsp;
            {device?.timeZoneId ?? 'wird automatisch erkannt'}
          </span>
          <button type="button" onClick={() => reminderStateQuery.refetch()} disabled={!device}>
            Aktualisieren
          </button>
        </div>
      </div>
    </div>
  );

  async function ensureServiceWorker(): Promise<ServiceWorkerRegistration> {
    if (!('serviceWorker' in navigator)) {
      throw new Error('Service Worker nicht verfügbar.');
    }
    const existing = await navigator.serviceWorker.getRegistration();
    if (existing) {
      return existing;
    }
    return navigator.serviceWorker.register('/sw.js');
  }
}

function renderStatus(slot: ReminderSlotDto, displayTime: string | null): string {
  if (!slot.active) {
    return 'Noch keine Uhrzeit festgelegt.';
  }
  if (slot.completed) {
    if (slot.completedAt) {
      return `Einnahme bestätigt um ${formatTime(slot.completedAt)}.`;
    }
    return 'Einnahme bestätigt.';
  }
  if (slot.reminderSentAt) {
    return `Erinnerung gesendet um ${formatTime(slot.reminderSentAt)}.`;
  }
  if (displayTime) {
    return `Geplant für ${displayTime}.`;
  }
  return 'Noch keine Uhrzeit festgelegt.';
}

function formatTime(value: string | null): string {
  if (!value) {
    return '--:--';
  }
  try {
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
      return value;
    }
    return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
  } catch {
    return value;
  }
}

function normalizeSlotTime(value: string | null): string | null {
  if (!value) {
    return null;
  }
  if (value.length >= 5) {
    return value.slice(0, 5);
  }
  return value;
}

function urlBase64ToUint8Array(base64String: string): Uint8Array {
  const padding = '='.repeat((4 - (base64String.length % 4)) % 4);
  const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/');
  const rawData = atob(base64);
  const outputArray = new Uint8Array(rawData.length);
  for (let i = 0; i < rawData.length; ++i) {
    outputArray[i] = rawData.charCodeAt(i);
  }
  return outputArray;
}

function messageFromError(error: unknown): string {
  if (error instanceof Error && error.message) {
    return error.message;
  }
  return 'Unbekannter Fehler.';
}

export default App;
