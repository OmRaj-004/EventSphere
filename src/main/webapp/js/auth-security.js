// EventSphere authentication form hardening.
// Prevents duplicate submissions and holds submit until a required Turnstile
// token is available. Verification itself is always done on the server.
(function () {
    'use strict';

    function buttonsOf(form) {
        return form.querySelectorAll('button[type="submit"], input[type="submit"]');
    }

    function guardedForms() {
        var forms = document.querySelectorAll('form');
        var list = [];
        for (var i = 0; i < forms.length; i++) {
            if (forms[i].querySelector('.cf-turnstile')) {
                list.push(forms[i]);
            }
        }
        return list;
    }

    function setBlocked(form, blocked) {
        form.setAttribute('data-es-captcha-blocked', blocked ? '1' : '0');
        var buttons = buttonsOf(form);
        for (var i = 0; i < buttons.length; i++) {
            buttons[i].disabled = blocked;
        }
    }

    window.esOnCaptchaSuccess = function () {
        var forms = guardedForms();
        for (var i = 0; i < forms.length; i++) {
            setBlocked(forms[i], false);
        }
    };

    window.esOnCaptchaExpired = function () {
        var forms = guardedForms();
        for (var i = 0; i < forms.length; i++) {
            setBlocked(forms[i], true);
        }
    };

    function init() {
        var forms = document.querySelectorAll('form');
        for (var i = 0; i < forms.length; i++) {
            (function (form) {
                if (form.getAttribute('data-es-guarded') === '1') {
                    return;
                }
                form.setAttribute('data-es-guarded', '1');

                if (form.querySelector('.cf-turnstile')) {
                    setBlocked(form, true);
                }

                form.addEventListener('submit', function (event) {
                    if (form.getAttribute('data-es-captcha-blocked') === '1') {
                        event.preventDefault();
                        return;
                    }
                    var buttons = buttonsOf(form);
                    for (var j = 0; j < buttons.length; j++) {
                        if (buttons[j].getAttribute('data-es-submitted') === '1') {
                            event.preventDefault();
                            return;
                        }
                        buttons[j].setAttribute('data-es-submitted', '1');
                        buttons[j].disabled = true;
                    }
                });
            })(forms[i]);
        }
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
})();
