import { Button, Space, message } from 'antd';
import { useMemo } from 'react';
import type { DetailAction } from '../api/types';

interface DetailActionBarProps {
  targetId?: number | string;
  onEdit?: () => void;
  onFlow?: () => void;
  onExport?: () => void;
  onViewLogs?: () => void;
}

export function DetailActionBar({ targetId, onEdit, onFlow, onExport, onViewLogs }: DetailActionBarProps) {
  const [msgApi, contextHolder] = message.useMessage();
  const actions = useMemo<DetailAction[]>(
    () => [
      { key: 'edit', label: '编辑' },
      { key: 'flow', label: '流转' },
      { key: 'export', label: '导出' },
      { key: 'copy-id', label: '复制ID' },
      { key: 'logs', label: '查看日志' },
    ],
    [],
  );

  const handleAction = async (key: string) => {
    if (key === 'edit') onEdit?.();
    if (key === 'flow') onFlow?.();
    if (key === 'export') onExport?.();
    if (key === 'logs') onViewLogs?.();
    if (key === 'copy-id') {
      if (targetId === undefined || targetId === null || String(targetId) === '') {
        msgApi.warning('当前对象没有可复制的ID');
        return;
      }
      try {
        await navigator.clipboard.writeText(String(targetId));
        msgApi.success(`ID ${targetId} 已复制`);
      } catch {
        msgApi.error('复制失败，请手动复制');
      }
    }
  };

  return (
    <Space wrap>
      {contextHolder}
      {actions.map((action) => (
        <Button key={action.key} onClick={() => void handleAction(action.key)}>
          {action.label}
        </Button>
      ))}
    </Space>
  );
}
