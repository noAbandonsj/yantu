(function () {
  function disableSubmittingButton(event) {
    const form = event.target;
    const button = form.querySelector('button[type="submit"]');
    if (button) {
      button.disabled = true;
    }
  }

  document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('form').forEach(function (form) {
      form.addEventListener('submit', disableSubmittingButton);
    });
  });
})();
