(function () {
  "use strict";

  const data = JSON.parse(document.getElementById("data").textContent);
  const languages = data.languages;
  const parts = data.parts;
  const SVG_NS = "http://www.w3.org/2000/svg";
  const METRICS = [
    ["median", "Median"], ["mean", "Mean"], ["min", "Minimum"], ["p95", "95th percentile"],
    ["p99", "99th percentile"], ["max", "Maximum"], ["first", "First run"],
  ];

  // ---- Elements

  function build(node, attributes, children) {
    for (const [name, value] of Object.entries(attributes || {})) {
      node.setAttribute(name, value);
    }
    node.append(...children.flat().filter(child => child !== null && child !== undefined && child !== false));
    return node;
  }

  function html(tag, attributes, ...children) {
    return build(document.createElement(tag), attributes, children);
  }

  function svg(tag, attributes, ...children) {
    return build(document.createElementNS(SVG_NS, tag), attributes, children);
  }

  function byId(id) {
    return document.getElementById(id);
  }

  function swatch(language) {
    return html("span", {class: "swatch", style: `background:${language.color}`});
  }

  function nameCell(language) {
    return {content: [swatch(language), language.name], class: "text"};
  }

  function legend(items) {
    return items.map(language => html("span", {}, swatch(language), language.name));
  }

  // A cell is text, a node, or an object with content and optional class, style, and title.
  function cellNode(tag, cell) {
    if (cell === null || typeof cell !== "object" || cell instanceof Node) {
      return html(tag, {}, cell);
    }
    const attributes = {};
    for (const name of ["class", "style", "title"]) {
      if (cell[name]) attributes[name] = cell[name];
    }
    return html(tag, attributes, cell.content);
  }

  function fillTable(id, header, rows) {
    byId(id).replaceChildren(
      html("thead", {}, html("tr", {}, header.map(cell => cellNode("th", cell)))),
      html("tbody", {}, rows.map(row =>
        html("tr", row.class ? {class: row.class} : {}, row.cells.map(cell => cellNode("td", cell))))));
  }

  // ---- Numbers

  function significant(value) {
    return value >= 100 ? value.toFixed(0) : value >= 10 ? value.toFixed(1) : value.toFixed(2);
  }

  function scaled(nanoseconds) {
    if (nanoseconds < 1e3) return [nanoseconds, "ns"];
    if (nanoseconds < 1e6) return [nanoseconds / 1e3, "µs"];
    if (nanoseconds < 1e9) return [nanoseconds / 1e6, "ms"];
    return [nanoseconds / 1e9, "s"];
  }

  function time(nanoseconds) {
    const [value, unit] = scaled(nanoseconds);
    return `${significant(value)} ${unit}`;
  }

  function axisTime(nanoseconds) {
    const [value, unit] = scaled(nanoseconds);
    return `${Number(significant(value))} ${unit}`;
  }

  function ratio(value) {
    return `${significant(value)}×`;
  }

  function logScale(min, max, start, end) {
    const low = Math.log(min);
    const span = Math.log(max) - low || 1;
    return value => start + (Math.log(value) - low) / span * (end - start);
  }

  // Returns the 1-2-5 ticks between min and max. A tick gets a label if it is at least `gap` away
  // from the labels that are already there. The powers of ten get their labels first.
  function logTicks(min, max, position, gap) {
    const ticks = [];
    for (let exponent = Math.floor(Math.log10(min)); exponent <= Math.ceil(Math.log10(max)); exponent++) {
      for (const multiple of [1, 2, 5]) {
        const value = multiple * Math.pow(10, exponent);
        if (value >= min && value <= max) ticks.push({value, major: multiple === 1, label: false});
      }
    }
    const labeled = [];
    for (const major of [true, false]) {
      for (const tick of ticks) {
        const free = labeled.every(other => Math.abs(position(other.value) - position(tick.value)) >= gap);
        if (tick.major === major && free) {
          tick.label = true;
          labeled.push(tick);
        }
      }
    }
    return ticks;
  }

  function rankedBy(valueOf) {
    return [...languages].sort((a, b) => valueOf(a) - valueOf(b));
  }

  function barChart(rows) {
    const width = 820, labelWidth = 84, textWidth = 190, rowHeight = 26, gap = 8;
    const longest = Math.max(...rows.map(row => row.value));
    const chart = svg("svg", {viewBox: `0 0 ${width} ${rows.length * (rowHeight + gap)}`, style: "max-width:820px"});
    rows.forEach((row, index) => {
      const y = index * (rowHeight + gap);
      const length = Math.max(2, row.value / longest * (width - labelWidth - textWidth));
      chart.append(
        svg("text", {x: labelWidth - 10, y: y + rowHeight / 2 + 4, "text-anchor": "end"}, row.label),
        svg("rect", {x: labelWidth, y, width: length, height: rowHeight, rx: 3, fill: row.color}),
        svg("text", {x: labelWidth + length + 8, y: y + rowHeight / 2 + 4}, row.text));
    });
    return chart;
  }

  // ---- Sections

  function renderIntro() {
    const machine = data.meta.machine;
    const values = {
      parts: parts.length,
      iterations: data.meta.iterations.toLocaleString("en-US"),
      startupRuns: data.meta.startupRuns,
    };
    if (data.baseline) {
      const python = languages.find(language => language.id === "python");
      values.baselineDate = new Date(data.baseline.generated).toLocaleDateString("en-GB", {dateStyle: "long"});
      values.baselineIterations = data.baseline.iterations.toLocaleString("en-US");
      values.pythonNow = python ? python.version : "";
      values.pythonBefore = data.baseline.versions.python || "";
    }
    for (const node of document.querySelectorAll("[data-fill]")) {
      node.textContent = values[node.dataset.fill];
    }
    const date = new Date(data.meta.generated).toLocaleString("en-GB", {dateStyle: "long", timeStyle: "short"});
    byId("subtitle").textContent = `${date}. ${machine.cpu}, ${machine.os}.`;
    byId("clock-step").hidden = !data.meta.clockStep;
  }

  function renderSummary() {
    const ranked = rankedBy(language => data.totals[language.id].median);
    const best = data.totals[ranked[0].id].median;
    const wins = Object.fromEntries(languages.map(language => [language.id, 0]));
    parts.forEach((part, index) => {
      wins[rankedBy(language => data.stats[language.id][index].median)[0].id]++;
    });
    byId("cards").append(...ranked.map((language, index) => {
      const median = data.totals[language.id].median;
      return html("div", {class: "card", style: `--c:${language.color}`},
        html("div", {class: "name"}, `${index + 1}. ${language.name}`),
        html("div", {class: "value"}, time(median)),
        html("div", {class: "muted"},
          index === 0 ? "median suite run, the fastest" : `median suite run, ${ratio(median / best)} the ${ranked[0].name} time`),
        html("div", {class: "muted"}, `fastest in ${wins[language.id]} of ${parts.length} parts`),
        html("div", {class: "muted"}, `part ratio ${data.partRatio[language.id].toFixed(2)} (geometric mean)`));
    }));
    byId("findings").append(...data.findings.map(line => html("li", {}, line)));
  }

  function renderSuite() {
    const ranked = rankedBy(language => data.totals[language.id].median);
    const best = data.totals[ranked[0].id].median;
    byId("suite-chart").append(barChart(ranked.map(language => {
      const median = data.totals[language.id].median;
      return {label: language.name, value: median, color: language.color, text: `${time(median)} (${ratio(median / best)})`};
    })));
    fillTable("suite-table",
      ["Language", "Median", "Mean", "Minimum", "Maximum", "Standard deviation", "95th percentile",
        "99th percentile", "First run", "Median / fastest", "Part ratio"],
      ranked.map(language => {
        const stats = data.totals[language.id];
        return {cells: [nameCell(language), time(stats.median), time(stats.mean), time(stats.min), time(stats.max),
          time(stats.stddev), time(stats.p95), time(stats.p99), time(stats.first), ratio(stats.median / best),
          data.partRatio[language.id].toFixed(2)]};
      }));
  }

  function dayColor(part) {
    return `hsl(${(part.day - 1) * 30},58%,${part.part === 1 ? 44 : 66}%)`;
  }

  function renderShares() {
    const width = 1000, left = 70, right = 4, rowHeight = 34, gap = 10;
    const ranked = rankedBy(language => data.totals[language.id].median);
    const chart = svg("svg", {viewBox: `0 0 ${width} ${ranked.length * (rowHeight + gap)}`});
    ranked.forEach((language, row) => {
      const medians = parts.map((part, index) => data.stats[language.id][index].median);
      const sum = medians.reduce((total, value) => total + value, 0);
      const y = row * (rowHeight + gap);
      chart.append(svg("text", {x: left - 10, y: y + rowHeight / 2 + 4, "text-anchor": "end"}, language.name));
      let x = left;
      parts.forEach((part, index) => {
        const share = medians[index] / sum;
        const length = share * (width - left - right);
        const percent = `${(100 * share).toFixed(share < 0.1 ? 1 : 0)}%`;
        chart.append(svg("rect", {x, y, width: Math.max(0, length - 0.6), height: rowHeight, fill: dayColor(part)},
          svg("title", {}, `${language.name}, ${part.label}: ${time(medians[index])}, ${percent} of the suite`)));
        if (length > 74) {
          chart.append(svg("text", {x: x + length / 2, y: y + rowHeight / 2 + 4, "text-anchor": "middle",
            style: `fill:${part.part === 1 ? "#fff" : "#111"};font-weight:600`}, `D${part.day} p${part.part}  ${percent}`));
        }
        x += length;
      });
    });
    byId("shares-chart").append(chart);
    const days = [...new Set(parts.map(part => part.day))];
    byId("shares-legend").append(...days.map(day => html("span", {},
      html("span", {class: "swatch", style: `background:${dayColor({day, part: 1})}`}),
      html("span", {class: "swatch", style: `background:${dayColor({day, part: 2})}`}), `Day ${day}`)));
  }

  function heat(value) {
    const share = Math.min(1, Math.log(value) / Math.log(100));
    return `background:hsla(${Math.round(130 - 130 * share)},75%,45%,${(0.14 + 0.22 * share).toFixed(2)})`;
  }

  function renderParts(metric) {
    const header = ["Part", {content: "What the solution does", class: "text"},
      ...languages.map(language => ({content: [swatch(language), language.name]})), "Slowest / fastest"];
    const rows = parts.map((part, index) => {
      const values = languages.map(language => data.stats[language.id][index][metric]);
      const best = Math.min(...values);
      return {
        class: part.part === 1 ? "day-start" : "",
        cells: [
          {content: [part.label, part.note ? html("span", {title: part.note}, " †") : null], title: part.title},
          {content: part.work, class: "text wrap"},
          ...values.map(value => ({
            content: [time(value), html("small", {}, ratio(value / best))],
            style: heat(value / best),
            class: value === best ? "best" : "",
          })),
          ratio(Math.max(...values) / best),
        ],
      };
    });
    fillTable("parts-table", header, rows);
  }

  function renderMetricControls() {
    const buttons = METRICS.map(([metric, label]) => {
      const button = html("button", {class: "option"}, label);
      button.addEventListener("click", () => {
        buttons.forEach(other => other.classList.toggle("active", other === button));
        renderParts(metric);
      });
      return button;
    });
    byId("metric-controls").append(...buttons);
    buttons[0].click();
  }

  function renderJava() {
    const java = data.stats.java;
    const others = languages.filter(language => language.id !== "java");
    if (!java || others.length === 0) {
      byId("java-chart").textContent = "This run has no Java results.";
      return;
    }
    byId("java-legend").append(...legend(others));

    const speeds = parts.map((part, index) =>
      others.map(language => java[index].median / data.stats[language.id][index].median));
    const min = Math.min(1, ...speeds.flat()) / 1.5;
    const max = Math.max(1, ...speeds.flat()) * 1.5;
    const width = 1000, left = 104, right = 18, top = 40, rowHeight = 22;
    const height = top + parts.length * rowHeight + 6;
    const x = logScale(min, max, left, width - right);
    const chart = svg("svg", {viewBox: `0 0 ${width} ${height}`});

    parts.forEach((part, index) => {
      if (part.day % 2 === 0) {
        chart.append(svg("rect", {x: 0, y: top + index * rowHeight, width, height: rowHeight, fill: "currentColor", opacity: 0.05}));
      }
    });
    for (const tick of logTicks(min, max, x, 64)) {
      chart.append(svg("line", {class: "grid", x1: x(tick.value), x2: x(tick.value), y1: top - 4, y2: height - 4}));
      if (tick.label) {
        chart.append(svg("text", {class: "axis", x: x(tick.value), y: top - 10, "text-anchor": "middle"},
          `${Number(tick.value.toPrecision(2))}×`));
      }
    }
    chart.append(
      svg("line", {class: "zero", x1: x(1), x2: x(1), y1: top - 4, y2: height - 4}),
      svg("text", {class: "axis", x: left, y: 12}, "← slower than Java"),
      svg("text", {class: "axis", x: width - right, y: 12, "text-anchor": "end"}, "faster than Java →"));

    parts.forEach((part, index) => {
      const y = top + index * rowHeight + rowHeight / 2;
      chart.append(svg("text", {x: left - 12, y: y + 4, "text-anchor": "end"}, part.label));
      others.forEach((language, column) => {
        const speed = speeds[index][column];
        const words = speed >= 1 ? `${ratio(speed)} faster than Java` : `${ratio(1 / speed)} slower than Java`;
        chart.append(svg("circle",
          {cx: x(speed), cy: y, r: 5.5, fill: language.color, stroke: "var(--bg)", "stroke-width": 1.2},
          svg("title", {}, `${language.name}, ${part.label}: ${words}`)));
      });
    });
    byId("java-chart").append(chart);
  }

  function renderSpread() {
    const width = 380, left = 54, right = 74, top = 6, rowHeight = 20;
    const height = top + languages.length * rowHeight + 20;
    byId("spread-charts").append(...parts.map((part, index) => {
      const stats = languages.map(language => data.stats[language.id][index]);
      const min = Math.max(1, Math.min(...stats.map(entry => entry.min))) * 0.8;
      const max = Math.max(...stats.map(entry => entry.p99)) * 1.25;
      const x = logScale(min, max, left, width - right);
      const chart = svg("svg", {viewBox: `0 0 ${width} ${height}`});
      for (const tick of logTicks(min, max, x, 46)) {
        chart.append(svg("line", {class: "grid", x1: x(tick.value), x2: x(tick.value), y1: top, y2: height - 16}));
        if (tick.label) {
          chart.append(svg("text", {class: "axis", x: x(tick.value), y: height - 3, "text-anchor": "middle"},
            axisTime(tick.value)));
        }
      }
      languages.forEach((language, row) => {
        const entry = stats[row];
        const y = top + row * rowHeight + rowHeight / 2;
        const low = x(Math.max(entry.min, 1));
        chart.append(
          svg("text", {x: left - 6, y: y + 4, "text-anchor": "end"}, language.name),
          svg("line", {x1: low, x2: x(entry.p99), y1: y, y2: y, stroke: language.color, "stroke-width": 1.5}),
          svg("rect", {x: x(entry.p25), y: y - 5, width: Math.max(1.5, x(entry.p75) - x(entry.p25)), height: 10,
            fill: language.color, "fill-opacity": 0.5}),
          svg("line", {x1: x(entry.median), x2: x(entry.median), y1: y - 7, y2: y + 7, stroke: language.color,
            "stroke-width": 2.5}),
          svg("text", {class: "axis", x: width - right + 6, y: y + 4}, time(entry.median)));
      });
      return html("div", {class: "mini"},
        html("div", {class: "mini-title"}, part.label, html("span", {class: "muted"}, `  ${part.title}`)),
        chart);
    }));
  }

  function renderWarmup() {
    const runs = data.meta.iterations;
    const state = {series: "suite", count: runs};
    const select = byId("warmup-series");
    select.append(html("option", {value: "suite"}, "Full suite"),
      ...parts.map((part, index) => html("option", {value: index}, part.label)));
    select.addEventListener("change", () => {
      state.series = select.value;
      draw();
    });
    byId("warmup-legend").append(...legend(languages));

    const ranges = runs > 50 ? [[runs, "All runs"], [50, "First 50 runs"]] : [[runs, "All runs"]];
    const buttons = ranges.map(([count, label]) => {
      const button = html("button", {class: "option"}, label);
      button.addEventListener("click", () => {
        state.count = count;
        draw();
      });
      return button;
    });
    byId("warmup-range").append(...buttons);

    function draw() {
      buttons.forEach((button, index) => button.classList.toggle("active", ranges[index][0] === state.count));
      const series = languages.map(language => {
        const samples = state.series === "suite" ? data.totalSamples[language.id] : data.samples[language.id][Number(state.series)];
        return samples.slice(0, state.count);
      });
      let min = Infinity, max = 1;
      for (const value of series.flat()) {
        min = Math.min(min, Math.max(value, 1));
        max = Math.max(max, value);
      }
      min *= 0.85;
      max *= 1.15;

      const width = 1000, height = 390, left = 62, right = 14, top = 10, bottom = 36;
      const x = index => left + (state.count === 1 ? 0 : index / (state.count - 1)) * (width - left - right);
      const y = logScale(min, max, height - bottom, top);
      const chart = svg("svg", {viewBox: `0 0 ${width} ${height}`});
      for (const tick of logTicks(min, max, y, 18)) {
        chart.append(svg("line", {class: "grid", x1: left, x2: width - right, y1: y(tick.value), y2: y(tick.value)}));
        if (tick.label) {
          chart.append(svg("text", {class: "axis", x: left - 8, y: y(tick.value) + 4, "text-anchor": "end"},
            axisTime(tick.value)));
        }
      }
      const step = state.count <= 60 ? 10 : state.count <= 300 ? 50 : 100;
      for (let run = 0; run <= state.count; run += step) {
        const number = Math.max(run, 1);
        chart.append(svg("text", {class: "axis", x: x(number - 1), y: height - bottom + 16, "text-anchor": "middle"}, number));
      }
      chart.append(svg("text", {class: "axis", x: (left + width - right) / 2, y: height - 3, "text-anchor": "middle"},
        "Suite run number"));
      series.forEach((values, row) => {
        const points = values.map((value, index) => `${x(index).toFixed(1)},${y(Math.max(value, 1)).toFixed(1)}`);
        chart.append(svg("polyline", {points: points.join(" "), fill: "none", stroke: languages[row].color,
          "stroke-width": 1.3, "stroke-linejoin": "round", opacity: 0.9}));
      });
      byId("warmup-chart").replaceChildren(chart);
    }
    draw();
  }

  function renderCold() {
    const ranked = rankedBy(language => data.startup[language.id].median);
    byId("cold-chart").append(barChart(ranked.map(language => {
      const median = data.startup[language.id].median;
      return {label: language.name, value: median, color: language.color, text: time(median)};
    })));
    fillTable("cold-table",
      ["Language", "New process, median", "Minimum", "Maximum", "First suite run in the benchmark",
        "Median suite run in the benchmark"],
      ranked.map(language => {
        const startup = data.startup[language.id];
        const total = data.totals[language.id];
        return {cells: [nameCell(language), time(startup.median), time(startup.min), time(startup.max),
          time(total.first), time(total.median)]};
      }));
  }

  function percentChange(before, after) {
    const percent = 100 * (after / before - 1);
    return `${percent < 0 ? "-" : "+"}${Math.abs(percent).toFixed(Math.abs(percent) < 9.95 ? 1 : 0)}%`;
  }

  // A change of less than 5% gets no color, because two runs of the same code can differ by that much.
  function changeColor(before, after) {
    const change = after / before - 1;
    if (Math.abs(change) < 0.05) return "";
    const share = Math.min(1, Math.abs(Math.log(after / before)) / Math.log(2));
    return `background:hsla(${change < 0 ? 130 : 0},75%,45%,${(0.14 + 0.24 * share).toFixed(2)})`;
  }

  function renderImprovements() {
    const previous = data.baseline;
    const compared = previous
      ? rankedBy(language => data.totals[language.id].median).filter(language => previous.totals[language.id]) : [];
    if (compared.length === 0) return;
    byId("improvements-section").hidden = false;
    byId("improvements-link").hidden = false;
    for (const cell of document.querySelectorAll("[data-language]")) {
      const language = languages.find(candidate => candidate.id === cell.dataset.language);
      if (language) cell.replaceChildren(swatch(language), language.name);
    }

    const width = 820, labelWidth = 84, textWidth = 300, rowHeight = 26, gap = 8;
    const fractions = compared.map(language => data.totals[language.id].median / previous.totals[language.id].median);
    const full = (width - labelWidth - textWidth) / Math.max(1, ...fractions);
    const chart = svg("svg", {viewBox: `0 0 ${width} ${compared.length * (rowHeight + gap)}`, style: "max-width:820px"});
    compared.forEach((language, index) => {
      const before = previous.totals[language.id].median;
      const after = data.totals[language.id].median;
      const y = index * (rowHeight + gap);
      chart.append(
        svg("text", {x: labelWidth - 10, y: y + rowHeight / 2 + 4, "text-anchor": "end"}, language.name),
        svg("rect", {x: labelWidth, y, width: full, height: rowHeight, rx: 3, fill: "currentColor", opacity: 0.16}),
        svg("rect", {x: labelWidth, y: y + 5, width: Math.max(2, fractions[index] * full), height: rowHeight - 10, rx: 2,
          fill: language.color}),
        svg("text", {x: labelWidth + Math.max(1, ...fractions) * full + 8, y: y + rowHeight / 2 + 4},
          `${time(before)} before, ${time(after)} now (${percentChange(before, after)})`));
    });
    byId("improvements-chart").append(chart);

    fillTable("improvements-table",
      ["Language", "Previous run, median", "This run, median", "Change", "Speed-up",
        "New process, previous run", "New process, this run", "Change"],
      compared.map(language => {
        const before = previous.totals[language.id].median;
        const after = data.totals[language.id].median;
        const coldBefore = previous.startup[language.id].median;
        const coldAfter = data.startup[language.id].median;
        return {cells: [nameCell(language), time(before), time(after),
          {content: percentChange(before, after), style: changeColor(before, after)}, ratio(before / after),
          time(coldBefore), time(coldAfter),
          {content: percentChange(coldBefore, coldAfter), style: changeColor(coldBefore, coldAfter)}]};
      }));

    const columns = languages.filter(language => previous.stats[language.id]);
    fillTable("improvements-parts",
      ["Part", ...columns.map(language => ({content: [swatch(language), language.name]}))],
      parts.map((part, index) => ({
        class: part.part === 1 ? "day-start" : "",
        cells: [{content: part.label, title: part.title}, ...columns.map(language => {
          const before = previous.stats[language.id][index].median;
          const after = data.stats[language.id][index].median;
          return {
            content: [percentChange(before, after), html("small", {}, `${time(before)} → ${time(after)}`)],
            style: changeColor(before, after),
          };
        })],
      })));
  }

  function renderMethod() {
    const machine = data.meta.machine;
    const cores = machine.performance_cores
      ? `${machine.cores} (${machine.performance_cores} performance cores)` : machine.cores;
    const facts = [["Processor", machine.cpu], ["Cores", cores],
      ["Memory", machine.memory_gb ? `${machine.memory_gb} GB` : null],
      ["Operating system", `${machine.os} (${machine.arch})`],
      ["Start of the run", data.meta.generated.replace("T", " ").replace(/([+-]\d\d:\d\d)$/, " UTC$1")],
      ["Load average at the start and at the end", data.meta.loadAverage ? data.meta.loadAverage.join(" and ") : null]];
    fillTable("machine-table", ["Machine", {content: "Value", class: "text"}],
      facts.filter(([, value]) => value).map(([name, value]) => ({cells: [name, {content: value, class: "text"}]})));
    fillTable("language-table",
      ["Language", {content: "Version", class: "text"}, {content: "Build", class: "text"},
        {content: "Command", class: "text"}, "Time for all suite runs"],
      languages.map(language => ({cells: [nameCell(language), {content: language.version, class: "text wrap"},
        {content: language.flags, class: "text"}, {content: html("code", {}, language.command), class: "text wrap"},
        `${language.benchSeconds.toFixed(1)} s`]})));
    fillTable("answers-table", ["Part", {content: "Puzzle", class: "text"}, {content: "Answer", class: "text"}],
      parts.map(part => ({cells: [part.label, {content: part.title, class: "text"},
        {content: html("code", {}, part.answer), class: "text"}]})));
  }

  function renderNumbers() {
    const rows = [];
    parts.forEach((part, index) => {
      languages.forEach((language, column) => {
        const stats = data.stats[language.id][index];
        rows.push({
          class: column === 0 ? "day-start" : "",
          cells: [part.label, nameCell(language), stats.count, time(stats.min), time(stats.p25), time(stats.median),
            time(stats.mean), time(stats.p75), time(stats.p95), time(stats.p99), time(stats.max), time(stats.stddev),
            `${(100 * stats.stddev / stats.mean).toFixed(1)}%`, time(stats.first)],
        });
      });
    });
    fillTable("numbers-table",
      ["Part", {content: "Language", class: "text"}, "Samples", "Minimum", "25th percentile", "Median", "Mean",
        "75th percentile", "95th percentile", "99th percentile", "Maximum", "Standard deviation", "CV", "First run"],
      rows);

    byId("download").addEventListener("click", () => {
      const fields = ["count", "min", "p25", "median", "mean", "p75", "p95", "p99", "max", "stddev", "first"];
      const lines = [["part", "language", "samples", ...fields.slice(1).map(field => `${field}_ns`)].join(",")];
      parts.forEach((part, index) => {
        for (const language of languages) {
          const stats = data.stats[language.id][index];
          lines.push([part.label, language.name, ...fields.map(field => Math.round(stats[field] * 10) / 10)].join(","));
        }
      });
      const link = html("a", {
        href: URL.createObjectURL(new Blob([lines.join("\n") + "\n"], {type: "text/csv"})),
        download: "aoc-2026-benchmark.csv",
      });
      document.body.append(link);
      link.click();
      link.remove();
    });
  }

  renderIntro();
  renderSummary();
  renderSuite();
  renderShares();
  renderMetricControls();
  renderJava();
  renderSpread();
  renderWarmup();
  renderCold();
  renderImprovements();
  renderMethod();
  renderNumbers();
})();
