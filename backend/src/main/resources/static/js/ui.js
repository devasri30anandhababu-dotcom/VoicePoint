(function () {
  function esc(str) {
    const div = document.createElement('div');
    div.textContent = str == null ? '' : String(str);
    return div.textContent;
  }

  function el(tag, attrs = {}, children = []) {
    const node = document.createElement(tag);
    Object.entries(attrs).forEach(([k, v]) => {
      if (v == null) return;
      if (k === 'className') node.className = v;
      else if (k === 'textContent') node.textContent = String(v);
      else if (k.startsWith('on') && typeof v === 'function') node.addEventListener(k.slice(2).toLowerCase(), v);
      else node.setAttribute(k, String(v));
    });
    (Array.isArray(children) ? children : [children]).forEach((c) => {
      if (c == null) return;
      node.appendChild(typeof c === 'string' ? document.createTextNode(c) : c);
    });
    return node;
  }

  function formatDate(iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    return d.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' });
  }

  function formatDateTime(iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    return d.toLocaleString(undefined, {
      year: 'numeric', month: 'short', day: 'numeric',
      hour: '2-digit', minute: '2-digit'
    });
  }

  function humanEnum(val) {
    if (!val) return '—';
    return String(val).replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (m) => m.toUpperCase());
  }

  function showBanner(containerId, message, type = 'info') {
    const box = document.getElementById(containerId);
    if (!box) return;
    box.replaceChildren();
    if (!message) return;
    box.appendChild(el('div', { className: 'alert alert-' + type, textContent: message }));
  }

  function renderSidebar(user, activePage) {
    const sidebar = document.getElementById('sidebar');
    if (!sidebar) return;
    const isManagement = user && (user.role === 'ADMIN' || user.role === 'STAFF');
    const links = isManagement
      ? [
          ['admin-dashboard.html', 'Dashboard'],
          ['manage-feedback.html', user.role === 'ADMIN' ? 'All Feedback' : 'Assigned & Dept'],
          ['manage-campaigns.html', 'Feedback Forms (Due)'],
          ['manage-students.html', 'Manage Students'],
          ['notifications.html', 'Notifications'],
          ['profile.html', 'Profile'],
        ]
      : [
          ['user-dashboard.html', 'My Feedback Forms'],
          ['submit-feedback.html', 'Submit Feedback'],
          ['my-feedback.html', 'My History'],
          ['notifications.html', 'Notifications'],
          ['profile.html', 'Profile'],
        ];

    if (user && user.role === 'ADMIN') {
      links.splice(4, 0,
        ['manage-staff.html', 'Staff (Teachers)'],
        ['manage-departments.html', 'Departments'],
        ['manage-categories.html', 'Categories'],
        ['manage-feedback-types.html', 'Feedback Types'],
        ['manage-users.html', 'All Users']
      );
    }

    const nav = el('nav', { className: 'sidebar-nav' },
      links.map(([href, label]) =>
        el('a', {
          href,
          className: 'sidebar-link' + (activePage === href ? ' active' : ''),
          textContent: label,
        })
      )
    );

    const logoutBtn = el('button', {
      className: 'btn btn-secondary btn-sm',
      style: 'width:100%;margin-top:10px;',
      textContent: 'Sign Out',
      onClick: async () => {
        try { await window.vpApi.post('/auth/logout'); } catch (_) {}
        window.location.href = 'login.html';
      },
    });

    sidebar.replaceChildren(
      el('a', { href: 'index.html', className: 'brand', textContent: 'VoicePoint' }),
      nav,
      el('div', { className: 'sidebar-footer' }, [
        el('div', { style: 'font-weight:600;color:#fff;', textContent: user ? user.fullName : '' }),
        el('div', { textContent: user ? humanEnum(user.role) + (user.departmentName ? ' · ' + user.departmentName : '') : '' }),
        logoutBtn,
      ])
    );
  }

  async function requireAuth(allowedRoles) {
    try {
      const user = await window.vpApi.get('/auth/me');
      if (allowedRoles && !allowedRoles.includes(user.role)) {
        window.location.href = user.role === 'USER' ? 'user-dashboard.html' : 'admin-dashboard.html';
        return null;
      }
      window.currentUser = user;
      return user;
    } catch (_) {
      window.location.href = 'login.html';
      return null;
    }
  }

  window.vpUi = { esc, el, formatDate, formatDateTime, humanEnum, showBanner, renderSidebar, requireAuth };
})();
