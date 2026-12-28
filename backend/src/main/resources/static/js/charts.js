(function () {
  function renderBarChart(containerId, items, teal = false) {
    const root = document.getElementById(containerId);
    if (!root) return;
    root.replaceChildren();
    if (!items || items.length === 0) {
      root.appendChild(window.vpUi.el('p', { className: 'field-hint', textContent: 'No data recorded yet.' }));
      return;
    }
    const max = Math.max(1, ...items.map((i) => Number(i.count || 0)));
    items.forEach((item) => {
      const pct = Math.round((Number(item.count || 0) / max) * 100);
      const fill = window.vpUi.el('div', {
        className: 'bar-fill' + (teal ? ' teal' : ''),
        style: 'width:' + pct + '%;',
      });
      root.appendChild(window.vpUi.el('div', { className: 'bar-row' }, [
        window.vpUi.el('span', { textContent: window.vpUi.humanEnum(item.name) }),
        window.vpUi.el('div', { className: 'bar-track' }, [fill]),
        window.vpUi.el('span', { className: 'mono', style: 'text-align:right;', textContent: String(item.count || 0) }),
      ]));
    });
  }

  window.vpCharts = { renderBarChart };
})();
