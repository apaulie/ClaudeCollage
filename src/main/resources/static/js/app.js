// Small bits of glue: CSRF for htmx, KaTeX for math, keyboard shortcuts for reviews.
(function () {
  "use strict";

  // Spring Security wants the CSRF token on every POST, including htmx ones.
  document.addEventListener("htmx:configRequest", function (event) {
    var header = document.querySelector('meta[name="csrf-header"]');
    var token = document.querySelector('meta[name="csrf-token"]');
    if (header && token) {
      event.detail.headers[header.content] = token.content;
    }
  });

  // The server marks math with these spans; KaTeX draws it in place.
  function renderMath(root) {
    if (typeof katex === "undefined") {
      return;
    }
    (root || document).querySelectorAll(".math-inline, .math-display").forEach(function (el) {
      if (el.dataset.rendered) {
        return;
      }
      var tex = el.textContent;
      try {
        katex.render(tex, el, {
          displayMode: el.classList.contains("math-display"),
          throwOnError: false,
          trust: false,
          strict: "ignore"
        });
        el.dataset.rendered = "1";
        el.setAttribute("title", tex);
      } catch (e) {
        el.textContent = tex;
      }
    });
  }

  document.addEventListener("DOMContentLoaded", function () { renderMath(document); });
  document.addEventListener("htmx:afterSettle", function (event) { renderMath(event.target); });

  // Reviews: Space shows the answer, 1-4 rate it.
  document.addEventListener("keydown", function (event) {
    var card = document.getElementById("review-card");
    if (!card || event.target.closest("input, textarea, select") || event.ctrlKey || event.metaKey || event.altKey) {
      return;
    }
    var button = null;
    if (event.key === " " || event.key === "Enter") {
      button = card.querySelector("[data-key='show']");
    } else if (/^[1-4]$/.test(event.key)) {
      button = card.querySelector("[data-key='" + event.key + "']");
    }
    if (button) {
      event.preventDefault();
      button.click();
    }
  });

  // Buttons that ask before deleting.
  document.addEventListener("submit", function (event) {
    var message = event.target.getAttribute("data-confirm");
    if (message && !window.confirm(message)) {
      event.preventDefault();
    }
  });
})();
