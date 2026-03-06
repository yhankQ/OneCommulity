import dayjs from 'dayjs';

export function friendlyTime(value?: string): string {
  if (!value) {
    return '-';
  }
  const now = dayjs();
  const target = dayjs(value);
  if (!target.isValid()) {
    return '-';
  }
  const diffSec = now.diff(target, 'second');
  if (diffSec < 60) {
    return '刚刚';
  }
  if (diffSec < 3600) {
    return `${Math.floor(diffSec / 60)}分钟前`;
  }
  if (diffSec < 86400) {
    return `${Math.floor(diffSec / 3600)}小时前`;
  }
  if (diffSec < 86400 * 7) {
    return `${Math.floor(diffSec / 86400)}天前`;
  }
  return target.format('YYYY-MM-DD HH:mm:ss');
}
