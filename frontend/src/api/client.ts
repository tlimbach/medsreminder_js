export async function api<T>(input: RequestInfo | URL, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers ?? {});
  if (!(init.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(input, {
    credentials: 'include',
    ...init,
    headers,
  });

  if (response.status === 204) {
    return undefined as T;
  }

  const contentType = response.headers.get('Content-Type') ?? '';
  const isJson = contentType.includes('application/json');
  const payload = isJson ? await response.json() : await response.text();

  if (!response.ok) {
    const message = typeof payload === 'string' ? payload : payload?.message;
    throw new Error(message ?? `Request failed with status ${response.status}`);
  }

  return payload as T;
}

export type DeviceRegistrationResponse = {
  device: DeviceDto;
  created: boolean;
};

export type DeviceDto = {
  id: number;
  publicId: string;
  timeZoneId: string | null;
  notificationHintDismissed: boolean;
  createdAt: string;
  updatedAt: string;
};

export type ReminderStateDto = {
  timeZoneId: string;
  slots: ReminderSlotDto[];
};

export type ReminderSlotDto = {
  slotIndex: number;
  time: string | null;
  active: boolean;
  completed: boolean;
  reminderDate: string | null;
  completedAt: string | null;
  reminderSentAt: string | null;
};

export type AppConfigResponse = {
  vapidPublicKey: string;
  pushSubject: string;
};
