/* PeopleSphere SPMS - shared behaviour */
(function () {
  'use strict';

  // Mobile sidebar toggle
  var sidebar = document.getElementById('sidebar');
  var backdrop = document.getElementById('sidebarBackdrop');
  var burger = document.getElementById('sidebarToggle');
  function toggleSidebar(open) {
    if (!sidebar) return;
    sidebar.classList.toggle('open', open);
    if (backdrop) backdrop.classList.toggle('show', open);
  }
  if (burger) burger.addEventListener('click', function () { toggleSidebar(!sidebar.classList.contains('open')); });
  if (backdrop) backdrop.addEventListener('click', function () { toggleSidebar(false); });

  // Show / hide password toggles: <button data-toggle-password="#fieldId">
  document.querySelectorAll('[data-toggle-password]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      var input = document.querySelector(btn.getAttribute('data-toggle-password'));
      if (!input) return;
      var show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      var icon = btn.querySelector('i');
      if (icon) icon.className = show ? 'bi bi-eye-slash' : 'bi bi-eye';
      btn.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
    });
  });

  // Confirmation modal for forms with data-confirm="message"
  var modalEl = document.getElementById('confirmModal');
  if (modalEl && window.bootstrap) {
    var modal = new bootstrap.Modal(modalEl);
    var pendingForm = null;
    document.querySelectorAll('form[data-confirm]').forEach(function (form) {
      form.addEventListener('submit', function (e) {
        if (form.dataset.confirmed === 'true') return;
        e.preventDefault();
        pendingForm = form;
        document.getElementById('confirmMessage').textContent = form.getAttribute('data-confirm');
        var btn = document.getElementById('confirmOk');
        btn.textContent = form.getAttribute('data-confirm-label') || 'Confirm';
        modal.show();
      });
    });
    document.getElementById('confirmOk').addEventListener('click', function () {
      if (!pendingForm) return;
      pendingForm.dataset.confirmed = 'true';
      modal.hide();
      pendingForm.submit();
    });
  }

  // Reject / approve with comment: buttons with data-review-form open the comment modal
  var reviewEl = document.getElementById('reviewModal');
  if (reviewEl && window.bootstrap) {
    var reviewModal = new bootstrap.Modal(reviewEl);
    var form = document.getElementById('reviewForm');
    document.querySelectorAll('[data-review-url]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        form.setAttribute('action', btn.getAttribute('data-review-url'));
        document.getElementById('reviewTitle').textContent = btn.getAttribute('data-review-title');
        var okBtn = document.getElementById('reviewOk');
        okBtn.textContent = btn.getAttribute('data-review-label');
        okBtn.className = 'btn ' + (btn.getAttribute('data-review-class') || 'btn-primary-x');
        var area = document.getElementById('reviewComment');
        area.required = btn.getAttribute('data-review-required') === 'true';
        area.value = '';
        reviewModal.show();
      });
    });
  }

  // Auto-dismiss success alerts
  document.querySelectorAll('.alert.auto-dismiss').forEach(function (el) {
    setTimeout(function () {
      if (window.bootstrap) bootstrap.Alert.getOrCreateInstance(el).close();
    }, 6000);
  });

  // Print buttons
  document.querySelectorAll('[data-print]').forEach(function (b) {
    b.addEventListener('click', function () { window.print(); });
  });
})();
