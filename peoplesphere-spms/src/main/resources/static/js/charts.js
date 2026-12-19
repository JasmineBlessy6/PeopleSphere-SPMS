/* HR dashboard charts. Data is provided by the server in window.SPMS_CHARTS. */
(function () {
  'use strict';
  var d = window.SPMS_CHARTS;
  if (!d || !window.Chart) return;
  var palette = ['#6c47ff', '#1b2a6b', '#12a46b', '#c98200', '#d63b4b', '#2b6cdf', '#a78bfa'];
  Chart.defaults.font.family = "'Plus Jakarta Sans', system-ui, sans-serif";
  Chart.defaults.color = '#6b7694';

  function make(id, config) {
    var el = document.getElementById(id);
    if (el) new Chart(el, config);
  }
  var grid = { color: '#eef0f8' };

  make('deptChart', {
    type: 'doughnut',
    data: { labels: d.deptLabels, datasets: [{ data: d.deptCounts, backgroundColor: palette, borderWidth: 2, borderColor: '#fff' }] },
    options: { maintainAspectRatio: false, cutout: '62%', plugins: { legend: { position: 'bottom' } } }
  });

  make('attendanceChart', {
    type: 'line',
    data: {
      labels: d.months,
      datasets: [
        { label: 'Present', data: d.present, borderColor: '#12a46b', backgroundColor: '#12a46b22', tension: .35, fill: true },
        { label: 'Late', data: d.late, borderColor: '#c98200', backgroundColor: '#c9820022', tension: .35 },
        { label: 'Absent', data: d.absent, borderColor: '#d63b4b', backgroundColor: '#d63b4b22', tension: .35 }
      ]
    },
    options: { maintainAspectRatio: false, interaction: { mode: 'index', intersect: false }, scales: { y: { beginAtZero: true, grid: grid }, x: { grid: { display: false } } }, plugins: { legend: { position: 'bottom' } } }
  });

  make('leaveChart', {
    type: 'bar',
    data: { labels: d.leaveLabels, datasets: [{ label: 'Requests', data: d.leaveCounts, backgroundColor: ['#c98200', '#12a46b', '#d63b4b', '#9aa3c0'], borderRadius: 8 }] },
    options: { maintainAspectRatio: false, scales: { y: { beginAtZero: true, ticks: { precision: 0 }, grid: grid }, x: { grid: { display: false } } }, plugins: { legend: { display: false } } }
  });

  make('payrollChart', {
    type: 'bar',
    data: { labels: d.months, datasets: [{ label: 'Net payroll', data: d.payroll, backgroundColor: '#6c47ff', borderRadius: 8 }] },
    options: {
      maintainAspectRatio: false,
      scales: { y: { beginAtZero: true, grid: grid, ticks: { callback: function (v) { return '₹' + Number(v).toLocaleString('en-IN'); } } }, x: { grid: { display: false } } },
      plugins: { legend: { display: false }, tooltip: { callbacks: { label: function (c) { return '₹' + Number(c.parsed.y).toLocaleString('en-IN'); } } } }
    }
  });
})();
