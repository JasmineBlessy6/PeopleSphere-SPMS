/* Login page: HR / Employee option switch. The server re-checks the choice against the stored role. */
(function () {
  'use strict';
  var hidden = document.getElementById('loginType');
  var label = document.getElementById('loginLabel');
  var tabs = document.querySelectorAll('.seg button');
  function select(type) {
    hidden.value = type;
    tabs.forEach(function (t) {
      var on = t.getAttribute('data-type') === type;
      t.classList.toggle('active', on);
      t.setAttribute('aria-selected', on ? 'true' : 'false');
    });
    label.textContent = type === 'HR' ? 'Sign in as HR Administrator' : 'Sign in as Employee';
  }
  tabs.forEach(function (t) { t.addEventListener('click', function () { select(t.getAttribute('data-type')); }); });
  select(hidden.value === 'HR' ? 'HR' : 'EMPLOYEE');
})();
