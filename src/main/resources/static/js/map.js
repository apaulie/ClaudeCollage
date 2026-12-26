// Draws the curriculum map with Cytoscape. Positions come from the server:
// one column per stage, optional courses in the last column.
(function () {
  "use strict";

  var container = document.getElementById("map");
  if (!container || typeof cytoscape === "undefined") {
    return;
  }

  function css(name) {
    return getComputedStyle(document.documentElement).getPropertyValue(name).trim();
  }

  fetch(container.dataset.src, { headers: { Accept: "application/json" }, credentials: "same-origin" })
    .then(function (response) {
      if (!response.ok) {
        throw new Error("HTTP " + response.status);
      }
      return response.json();
    })
    .then(function (data) {
      var elements = [];
      data.groups.forEach(function (g) {
        elements.push({ data: { id: g.id, label: g.label }, classes: "group" });
      });
      data.nodes.forEach(function (n) {
        var label = n.label + "\n" + (n.status === "done" ? "Done" : n.percent + "%");
        elements.push({
          data: { id: n.id, label: label, parent: n.parent, url: n.url },
          position: { x: n.x, y: n.y },
          classes: "course " + n.status + (n.optional ? " optional" : "")
        });
      });
      data.edges.forEach(function (e) {
        elements.push({ data: { id: e.id, source: e.source, target: e.target } });
      });

      var cy = cytoscape({
        container: container,
        elements: elements,
        layout: { name: "preset", padding: 30 },
        wheelSensitivity: 0.3,
        minZoom: 0.3,
        maxZoom: 2,
        autoungrabify: true,
        boxSelectionEnabled: false,
        style: [
          {
            selector: "node.group",
            style: {
              label: "data(label)",
              "text-valign": "top",
              "text-halign": "center",
              "font-size": 15,
              "font-weight": 600,
              color: css("--text"),
              "background-color": css("--panel"),
              "background-opacity": 1,
              "border-width": 1,
              "border-color": css("--line"),
              shape: "round-rectangle",
              padding: 22,
              "text-margin-y": -8
            }
          },
          {
            selector: "node.course",
            style: {
              label: "data(label)",
              "text-wrap": "wrap",
              "text-max-width": 190,
              "text-valign": "center",
              "text-halign": "center",
              "font-size": 13,
              width: 210,
              height: 74,
              shape: "round-rectangle",
              "background-color": css("--status-not-started"),
              color: css("--on-status"),
              "border-width": 2,
              "border-color": css("--line-strong")
            }
          },
          { selector: "node.in-progress", style: { "background-color": css("--status-in-progress"), "border-style": "dashed", "border-width": 3 } },
          { selector: "node.done", style: { "background-color": css("--status-done"), "border-width": 4, "border-style": "double" } },
          { selector: "node.optional", style: { "background-opacity": 0.75, "border-style": "dotted" } },
          {
            selector: "edge",
            style: {
              width: 2,
              "curve-style": "bezier",
              "line-color": css("--edge"),
              "target-arrow-color": css("--edge"),
              "target-arrow-shape": "triangle",
              "arrow-scale": 1.2
            }
          },
          { selector: "node.course.hover", style: { "border-color": css("--accent"), "border-width": 4 } },
          { selector: "edge.lit", style: { "line-color": css("--accent"), "target-arrow-color": css("--accent"), width: 3 } }
        ]
      });

      cy.fit(undefined, 30);
      cy.on("tap", "node.course", function (event) {
        window.location.href = event.target.data("url");
      });
      // Hovering a course lights up its arrows, so you can see what it needs and unlocks.
      cy.on("mouseover", "node.course", function (event) {
        container.style.cursor = "pointer";
        event.target.addClass("hover");
        event.target.connectedEdges().addClass("lit");
      });
      cy.on("mouseout", "node.course", function (event) {
        container.style.cursor = "";
        event.target.removeClass("hover");
        event.target.connectedEdges().removeClass("lit");
      });
      document.getElementById("map-fit").addEventListener("click", function () { cy.fit(undefined, 30); });
    })
    .catch(function (error) {
      container.textContent = "The map couldn't load (" + error.message + "). The list below has every course.";
    });
})();
