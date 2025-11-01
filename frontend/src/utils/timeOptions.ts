export function buildTimeOptions(): string[] {
  const start = 5 * 60;
  const end = 22 * 60;
  const step = 30;
  const values: string[] = [];
  for (let minutes = start; minutes <= end; minutes += step) {
    const hours = Math.floor(minutes / 60);
    const mins = minutes % 60;
    values.push(`${hours.toString().padStart(2, '0')}:${mins.toString().padStart(2, '0')}`);
  }
  return values;
}
