function formatRoleText(role) {
  const code = String(role || '').toUpperCase();
  const map = {
    STAFF: '物业员工',
    MANAGER: '物业经理',
    ADMIN: '管理员',
    SUPER_ADMIN: '超级管理员',
    OWNER: '业主'
  };
  return map[code] || '物业员工';
}

module.exports = {
  formatRoleText
};
