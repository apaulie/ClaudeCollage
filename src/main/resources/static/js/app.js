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

  // Write-ups: a live word count under each answer that has a word target.
  function countWords(text) {
    var words = text.trim().split(/\s+/);
    if (words.length === 1 && words[0] === "") {
      return 0;
    }
    return words.length;
  }

  function updateWordCount(field) {
    var counter = document.querySelector('[data-word-count-for="' + field.id + '"]');
    if (!counter) {
      return;
    }
    var count = countWords(field.value);
    var label = " words";
    if (count === 1) {
      label = " word";
    }
    counter.textContent = count + label;
  }

  document.addEventListener("input", function (event) {
    if (event.target.hasAttribute("data-word-target")) {
      updateWordCount(event.target);
    }
  });

  document.addEventListener("DOMContentLoaded", function () {
    document.querySelectorAll("[data-word-target]").forEach(updateWordCount);
  });

  // Write-ups: the Copy button copies the finished text next to it.
  function showCopied(button) {
    var originalLabel = button.textContent;
    button.textContent = "Copied";
    window.setTimeout(function () { button.textContent = originalLabel; }, 2000);
  }

  document.addEventListener("click", function (event) {
    var button = event.target.closest("[data-copy-target]");
    if (!button) {
      return;
    }
    var box = document.getElementById(button.getAttribute("data-copy-target"));
    if (!box) {
      return;
    }

    if (navigator.clipboard && window.isSecureContext) {
      navigator.clipboard.writeText(box.value).then(function () { showCopied(button); });
      return;
    }

    // Older browsers, or a page opened without HTTPS: select the text and copy it the old way.
    box.select();
    document.execCommand("copy");
    showCopied(button);
  });

  // Buttons that ask before deleting.
  document.addEventListener("submit", function (event) {
    var message = event.target.getAttribute("data-confirm");
    if (message && !window.confirm(message)) {
      event.preventDefault();
    }
  });
})();
