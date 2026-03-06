export function exportRowsToExcel(fileName: string, headers: string[], rows: Array<Array<string | number>>) {
  // Use an HTML table wrapped as xls so Excel/WPS can open it directly without extra deps.
  const escape = (value: string | number) =>
    String(value ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');

  const visualLength = (value: string | number) =>
    String(value ?? '')
      .split('')
      .reduce((total, ch) => total + (/[\u4e00-\u9fff]/.test(ch) ? 2 : 1), 0);

  const formatNow = () => {
    const now = new Date();
    const pad2 = (n: number) => String(n).padStart(2, '0');
    return `${now.getFullYear()}-${pad2(now.getMonth() + 1)}-${pad2(now.getDate())} ${pad2(now.getHours())}:${pad2(now.getMinutes())}:${pad2(now.getSeconds())}`;
  };

  const colWidths = headers.map((header, colIndex) => {
    const maxLen = rows.reduce((max, row) => {
      const cell = row[colIndex] ?? '';
      return Math.max(max, visualLength(cell));
    }, visualLength(header));
    return Math.min(420, Math.max(96, maxLen * 9 + 24));
  });

  const colgroup = `<colgroup>${colWidths.map((w) => `<col style="width:${w}px;" />`).join('')}</colgroup>`;
  const thead = `<tr>${headers.map((h) => `<th>${escape(h)}</th>`).join('')}</tr>`;
  const tbody = rows
    .map(
      (line) =>
        `<tr>${line
          .map((cell) => `<td class="${typeof cell === 'number' ? 'num-cell' : ''}">${escape(cell)}</td>`)
          .join('')}</tr>`,
    )
    .join('');

  const html = `\uFEFF<html>
<head>
  <meta charset="utf-8" />
  <style>
    body { margin: 0; padding: 24px; background: #f5f7fb; font-family: "Microsoft YaHei", "PingFang SC", "Segoe UI", Arial, sans-serif; color: #1f2937; }
    .sheet { background: #ffffff; border: 1px solid #dbe2ea; border-radius: 10px; overflow: hidden; }
    .meta { padding: 16px 18px 10px; border-bottom: 1px solid #e6ecf2; }
    .title { margin: 0 0 6px; font-size: 20px; font-weight: 700; color: #0f172a; }
    .sub { margin: 0; font-size: 12px; color: #64748b; }
    table { width: 100%; border-collapse: collapse; table-layout: fixed; }
    thead th { background: #1677ff; color: #ffffff; font-weight: 600; text-align: left; border: 1px solid #c7d6ea; padding: 10px 12px; white-space: nowrap; }
    tbody td { border: 1px solid #d8e1eb; padding: 9px 12px; font-size: 13px; vertical-align: top; word-break: break-all; background: #ffffff; }
    tbody tr:nth-child(even) td { background: #f8fbff; }
    .num-cell { text-align: right; font-variant-numeric: tabular-nums; }
  </style>
</head>
<body>
  <div class="sheet">
    <div class="meta">
      <p class="title">${escape(fileName)}</p>
      <p class="sub">导出时间：${escape(formatNow())} | 总行数：${rows.length}</p>
    </div>
    <table>
      ${colgroup}
      <thead>${thead}</thead>
      <tbody>${tbody}</tbody>
    </table>
  </div>
</body>
</html>`;

  const blob = new Blob([html], { type: 'application/vnd.ms-excel;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = `${fileName}.xls`;
  link.click();
  URL.revokeObjectURL(url);
}
