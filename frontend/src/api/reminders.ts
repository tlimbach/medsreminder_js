import {
  api,
  DeviceDto,
  DeviceRegistrationResponse,
  ReminderStateDto,
  AppConfigResponse,
} from './client';

export async function registerDevice(publicId?: string): Promise<DeviceRegistrationResponse> {
  return api<DeviceRegistrationResponse>('/api/devices', {
    method: 'POST',
    body: JSON.stringify({ publicId }),
  });
}

export async function fetchDevice(publicId: string): Promise<DeviceDto> {
  return api<DeviceDto>(`/api/devices/${encodeURIComponent(publicId)}`);
}

export async function updateDeviceTimeZone(publicId: string, timeZoneId: string): Promise<DeviceDto> {
  return api<DeviceDto>(`/api/devices/${encodeURIComponent(publicId)}/timezone`, {
    method: 'PUT',
    body: JSON.stringify({ timeZoneId }),
  });
}

export async function updateNotificationHint(publicId: string, dismissed: boolean): Promise<DeviceDto> {
  return api<DeviceDto>(`/api/devices/${encodeURIComponent(publicId)}/notification-hint`, {
    method: 'PUT',
    body: JSON.stringify({ dismissed }),
  });
}

export async function fetchReminderState(publicId: string): Promise<ReminderStateDto> {
  return api<ReminderStateDto>(`/api/reminders/${encodeURIComponent(publicId)}`);
}

export async function setSlotTime(publicId: string, slotIndex: number, time: string | null): Promise<ReminderStateDto> {
  return api<ReminderStateDto>(`/api/reminders/${encodeURIComponent(publicId)}/slots/${slotIndex}/time`, {
    method: 'PUT',
    body: JSON.stringify({ time }),
  });
}

export async function setSlotCompleted(publicId: string, slotIndex: number, completed: boolean): Promise<ReminderStateDto> {
  return api<ReminderStateDto>(`/api/reminders/${encodeURIComponent(publicId)}/slots/${slotIndex}/completion`, {
    method: 'PUT',
    body: JSON.stringify({ completed }),
  });
}

export async function registerSubscription(publicId: string, payload: PushSubscriptionJSON): Promise<DeviceDto> {
  const { endpoint, keys } = payload;
  if (!endpoint || !keys?.p256dh || !keys?.auth) {
    throw new Error('Ungültiges Push-Subscription-Objekt.');
  }
  return api<DeviceDto>(`/api/devices/${encodeURIComponent(publicId)}/subscriptions`, {
    method: 'POST',
    body: JSON.stringify({
      endpoint,
      p256dh: keys.p256dh,
      auth: keys.auth,
    }),
  });
}

export async function removeSubscription(publicId: string, endpoint: string): Promise<void> {
  await api<void>(`/api/devices/${encodeURIComponent(publicId)}/subscriptions`, {
    method: 'DELETE',
    body: JSON.stringify({ endpoint }),
  });
}

export async function fetchAppConfig(): Promise<AppConfigResponse> {
  return api<AppConfigResponse>('/api/config');
}

export async function triggerTestNotification(publicId: string): Promise<void> {
  await api<void>(`/api/devices/${encodeURIComponent(publicId)}/subscriptions/test`, {
    method: 'POST',
    body: JSON.stringify({}),
  });
}
