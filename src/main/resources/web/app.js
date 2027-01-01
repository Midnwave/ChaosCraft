/* The ChaosCraft panel. Everything from the server is added as text, never as HTML. */
'use strict';
(() => {
  const TABS = ['overview', 'difficulty', 'attacks', 'boss', 'sun', 'blood', 'oblivion', 'mobs', 'look', 'settings'];
  // Only some modes have one of these, and never more than one
  const OWN_TABS = ['boss', 'sun', 'blood', 'oblivion'];
  // A mode that is only there to be looked at has nothing for these
  const ROUND_TABS = ['difficulty', 'attacks', 'mobs'];
  const SHOW_STATUS = 'Only its beginning';
  const MOVES = {
    JUMP: ['Jump', 'var(--jump)'], SNEAK: ['Sneak', 'var(--sneak)'], REPOSITION: ['Move', '#6ad48a'],
    KEEP_MOVING: ['Keep moving', '#63d8f0'], COVER: ['Take cover', '#4d8dff'], TEAM: ['Team up', '#ff8fc7'],
    STAND_STILL: ['Freeze', '#9fd4ff'], LOOK_AWAY: ['Look away', '#b06bff'], WATCH: ['Keep watching', '#e8e2d0'],
    STRIKE: ['Smash it', '#ffd84a'], AREA: ['Get out', '#ff7a5c'],
    REFLECT: ['Hit it back', '#ff9f43'], GATHER: ['Gather', '#7ee0c3'], CARRY: ['Carry it', '#e0b07e'],
    HOLD: ['Hold the spot', '#8fb8ff'], HUDDLE: ['Group up', '#ff8fc8'], SCATTER: ['Spread out', '#c3f06a'],
    LURE: ['Lure it', '#d98cff'], UNMASK: ['Find the real one', '#f2f2f2'], ORDER: ['In order', '#6fe3ff']
  };
  const TYPES = {
    BLOCK_DISPLAY: 'Block display', ENVIRONMENTAL: 'Environmental', MODEL_ENGINE: 'ModelEngine', BOSS: 'Boss'
  };
  const HEAT = ['#5fd38d', '#7fd87a', '#a9db67', '#d3d957', '#f0cb4c', '#f7b043', '#fa923c', '#fb723a', '#fa5340', '#f4364c'];
  // Pages that do not belong to a mode
  const BADGES_PAGE = {
    id: 'badges', title: 'Badges', color: '#ffb52e',
    summary: 'What players can earn and wear by their name. Make new ones, set how and when they are earned, and give them out.'
  };

  const PACKS_PAGE = {
    id: 'packs', title: 'Resource packs', color: '#4fc4b4',
    summary: 'The textures, sounds and models players download when they join. ChaosCraft sends them in order, and hosts the ones that are files on your server.'
  };

  const UPDATES_PAGE = {
    id: 'updates', title: 'Updates', color: '#f0cb4c',
    summary: 'What has changed in ChaosCraft, newest first. It lists what is in the build your server is running.'
  };
  const PAGES = { badges: BADGES_PAGE, packs: PACKS_PAGE, updates: UPDATES_PAGE };

  const ICONS = {
    chain: 'M10 14a4 4 0 0 1 0-5.6l2.4-2.4a4 4 0 0 1 5.6 5.6l-1.4 1.4M14 10a4 4 0 0 1 0 5.6L11.6 18A4 4 0 0 1 6 12.4L7.4 11',
    rot: 'M12 3l7 5-2.6 11H7.6L5 8zM12 3v9l-4.4 7M12 12l7-4',
    eye: 'M2.5 12s3.5-6.5 9.5-6.5 9.5 6.5 9.5 6.5-3.5 6.5-9.5 6.5S2.5 12 2.5 12zM12 9.2a2.8 2.8 0 1 0 0 5.6 2.8 2.8 0 0 0 0-5.6z',
    blood: 'M12 3c3.6 4.6 6 7.8 6 11a6 6 0 0 1-12 0c0-3.2 2.4-6.4 6-11zM9.4 14.4a2.6 2.6 0 0 0 2.6 2.6',
    unknown: 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM9.5 9.7a2.5 2.5 0 1 1 3.5 2.3c-.7.3-1 .8-1 1.7M12 16.7v.1',
    moon: 'M20 14.6A8.6 8.6 0 1 1 9.4 4a7 7 0 0 0 10.6 10.6z',
    snow: 'M12 3v18M4.2 7.5l15.6 9M4.2 16.5l15.6-9M9.5 4.5L12 6.5l2.5-2M9.5 19.5L12 17.5l2.5 2',
    flame: 'M12 3c.8 4 6 5.4 6 11a6 6 0 0 1-12 0c0-2.8 1.6-4 2-6.2 2 1 2.8 2.8 2.8 4.6 1.4-1.8 2-5.4 1.2-9.4z',
    paw: 'M12 12c2.8 0 5 3 5 5.2 0 2.8-3 1.8-5 1.8s-5 1-5-1.8C7 15 9.2 12 12 12zM6 9.5v1M10 5.5v1M14 5.5v1M18 9.5v1',
    seer: 'M3 13s3.2-5.5 9-5.5S21 13 21 13s-3.2 5.5-9 5.5S3 13 3 13zM12 10.8a2.2 2.2 0 1 0 0 4.4 2.2 2.2 0 0 0 0-4.4zM12 2v2.5M5 4.5l1.6 2M19 4.5l-1.6 2',
    sun: 'M3 18h18M6.5 18a5.5 5.5 0 0 1 11 0M12 5v3.5M4.6 9.6l2.4 2.1M19.4 9.6L17 11.7',
    book: 'M5 19.5V5.5A2.5 2.5 0 0 1 7.5 3H19v15H7.5A2.5 2.5 0 0 0 5 20.5 1.5 1.5 0 0 0 6.5 22H19',
    chev: 'M9 5l7 7-7 7',
    pack: 'M4 7.5L12 3l8 4.5v9L12 21l-8-4.5zM4 7.5l8 4.5 8-4.5M12 12v9M8 5.2l8 4.6',
    play: 'M7 5l12 7-12 7z',
    pause: 'M8 5v14M16 5v14',
    restart: 'M4.5 12a7.5 7.5 0 1 0 2.4-5.5M4.5 3.5V8H9',
    medal: 'M12 9.5a5.5 5.5 0 1 0 0 11 5.5 5.5 0 0 0 0-11zM8.3 10.8L4.8 3.5h4.4l2.8 5 2.8-5h4.4l-3.5 7.3M12 13v4',
    log: 'M12 7.5V12l3 2M3.8 12a8.2 8.2 0 1 0 2.5-5.9M4.5 3.5v4h4',
    dice: 'M5 4h14a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1zM8.5 8.5v.1M15.5 8.5v.1M12 12v.1M8.5 15.5v.1M15.5 15.5v.1'
  };

  const $ = (selector, root = document) => root.querySelector(selector);

  function h(tag, props, ...kids) {
    const node = document.createElement(tag);
    for (const [key, value] of Object.entries(props || {})) {
      if (value === undefined || value === null || value === false) continue;
      if (key === 'class') node.className = value;
      else if (key === 'text') node.textContent = value;
      else if (key === 'style') node.style.cssText = value;
      else if (key.startsWith('on')) node.addEventListener(key.slice(2), value);
      else if (key === 'checked' || key === 'disabled') node[key] = value;
      else node.setAttribute(key, value === true ? '' : value);
    }
    node.append(...kids.flat(Infinity).filter(k => k !== null && k !== undefined && k !== false));
    return node;
  }

  function icon(name, cls) {
    const ns = 'http://www.w3.org/2000/svg';
    const svg = document.createElementNS(ns, 'svg');
    svg.setAttribute('viewBox', '0 0 24 24');
    svg.setAttribute('fill', name === 'play' ? 'currentColor' : 'none');
    svg.setAttribute('stroke', 'currentColor');
    svg.setAttribute('stroke-width', '1.9');
    svg.setAttribute('stroke-linecap', 'round');
    svg.setAttribute('stroke-linejoin', 'round');
    svg.setAttribute('aria-hidden', 'true');
    if (cls) svg.setAttribute('class', cls);
    const path = document.createElementNS(ns, 'path');
    path.setAttribute('d', ICONS[name] || ICONS.chain);
    svg.append(path);
    return svg;
  }

  const pretty = text => text.replace(/[._-]+/g, ' ').replace(/^\w/, c => c.toUpperCase());
  /** Words as they are, starting with a capital. */
  const sentence = text => text.charAt(0).toUpperCase() + text.slice(1);
  const tidy = n => Number.isInteger(n) ? String(n) : String(Math.round(n * 1000) / 1000);
  /** What a number may be, in words. Damage has no highest value. */
  const between = (min, max) => max == null ? `${tidy(min)} or more` : `${tidy(min)} to ${tidy(max)}`;

  // ---------- Talking to the server ----------

  async function api(path, body) {
    let response;
    try {
      response = await fetch('/api/' + path, body === undefined ? undefined : {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'X-CC-Panel': '1' },
        body: JSON.stringify(body)
      });
    } catch {
      throw new Error('Cannot reach the server');
    }
    const data = await response.json().catch(() => ({}));
    if (response.status === 401 && path !== 'login') showSignIn(data.error);
    if (!response.ok) throw new Error(data.error || 'The server did not answer');
    return data;
  }

  function toast(message, bad) {
    const node = h('div', { class: 'toast' + (bad ? ' error' : ''), text: message });
    const box = $('#toasts');
    box.append(node);
    while (box.children.length > 4) box.firstChild.remove();
    setTimeout(() => {
      node.classList.add('leaving');
      setTimeout(() => node.remove(), 260);
    }, 3400);
  }

  const fail = error => toast(error.message, true);

  // ---------- State ----------

  let info = null;
  const at = { mode: null, tab: 'overview' };
  let drawing = 0;
  let showcase = null;
  let poller = null;

  const mode = () => info.modes.find(m => m.id === at.mode);

  // ---------- Starting up and signing in ----------

  function showSignIn(message) {
    $('#boot').hidden = true;
    $('#app').hidden = true;
    closeModal(true);
    stopShowcase();
    clearInterval(poller);
    $('#signin').hidden = false;
    if (message) $('#signin-message').textContent = message;
  }

  async function boot() {
    backdrop();
    const token = location.hash.startsWith('#t=') ? location.hash.slice(3) : null;
    if (token) {
      // Out of the address bar and history before anything else
      history.replaceState(null, '', location.pathname);
      try {
        await api('login', { token });
      } catch (error) {
        showSignIn(error.message);
        $('.signin-card').classList.add('shake');
        return;
      }
    }
    try {
      info = await api('state');
    } catch (error) {
      showSignIn(error.message);
      return;
    }
    $('#boot').hidden = true;
    $('#signin').hidden = true;
    $('#app').hidden = false;
    $('#who').textContent = info.who;
    $('#debug').replaceChildren(switchFor(info.debug, async box => {
      try {
        info = await api('debug', { on: box.checked });
        toast(info.debug ? 'Debug mode on: attacks are labelled in the game' : 'Debug mode off');
      } catch (error) {
        box.checked = !box.checked;
        fail(error);
      }
    }, 'Debug mode'));
    buildRail();
    route();
    poller = setInterval(refreshState, 15000);
    api('updates').then(data => badge(unseen(data.updates.length))).catch(() => { /* only the badge is missing */ });
  }

  async function refreshState() {
    if (document.hidden) return;
    try {
      info = await api('state');
      $('#debug input').checked = info.debug;
      for (const m of info.modes) {
        const link = $(`.mode-link[data-mode="${m.id}"] small`);
        if (link) railStatus(link, m);
      }
      drawChips();
    } catch { /* the next try may work */ }
  }

  // ---------- Navigation ----------

  function buildRail() {
    const nav = $('#modes');
    nav.querySelectorAll('.mode-link').forEach(n => n.remove());
    info.modes.forEach((m, i) => {
      const small = h('small');
      railStatus(small, m);
      const link = h('a', { class: 'mode-link', href: `#/${m.id}/overview`, 'data-mode': m.id, style: `--i:${i};--tint:${m.color}` },
        icon(m.icon), h('span', { class: 'label' }, h('strong', { text: m.title }), small));
      link.addEventListener('click', event => {
        // Keeps the tab you were on
        event.preventDefault();
        location.hash = `#/${m.id}/${at.tab}`;
      });
      nav.append(link);
    });
    nav.append(h('a', { class: 'mode-link apart', href: '#/badges', 'data-mode': 'badges', style: `--i:${info.modes.length};--tint:${BADGES_PAGE.color}` },
      icon('medal'), h('span', { class: 'label' }, h('strong', { text: BADGES_PAGE.title }), h('small', { text: 'What players can earn' }))));
    nav.append(h('a', { class: 'mode-link', href: '#/packs', 'data-mode': 'packs', style: `--i:${info.modes.length + 1};--tint:${PACKS_PAGE.color}` },
      icon('pack'), h('span', { class: 'label' }, h('strong', { text: PACKS_PAGE.title }), h('small', { text: 'What players download' }))));
    nav.append(h('a', { class: 'mode-link', href: '#/updates', 'data-mode': 'updates', style: `--i:${info.modes.length + 2};--tint:${UPDATES_PAGE.color}` },
      icon('log'), h('span', { class: 'label' }, h('strong', { text: UPDATES_PAGE.title }), h('small', { text: 'What has changed' }))));
  }

  function railStatus(node, m) {
    node.replaceChildren(m.active ? h('span', { class: 'live', text: 'Live' }) : m.show ? SHOW_STATUS : m.presetName);
  }

  function route() {
    if (!info) return;
    const [, wantedMode, wantedTab] = location.hash.split('/');
    const before = at.mode + '/' + at.tab;
    const fallback = info.modes.find(m => m.active) || info.modes.find(m => m.id === 'chain') || info.modes[0];
    at.mode = PAGES[wantedMode] || info.modes.some(m => m.id === wantedMode) ? wantedMode : fallback.id;
    at.tab = TABS.includes(wantedTab) ? wantedTab : 'overview';
    // From the boss of one mode it goes on to what another one has in its place
    if (OWN_TABS.includes(at.tab)) at.tab = mode()?.own || 'overview';
    if (mode()?.show && ROUND_TABS.includes(at.tab)) at.tab = 'overview';
    if (before !== at.mode + '/' + at.tab) window.scrollTo({ top: 0, behavior: 'smooth' });
    render(before.split('/')[0] !== at.mode);
  }

  function render(newMode) {
    const m = PAGES[at.mode] || mode();
    $('.tabs').hidden = Boolean(PAGES[at.mode]);
    document.documentElement.style.setProperty('--accent', m.color);
    document.title = `${m.title} · ChaosCraft`;

    for (const link of document.querySelectorAll('.mode-link')) {
      const current = link.dataset.mode === at.mode;
      link.classList.toggle('current', current);
      if (current) {
        const marker = $('#modes .marker');
        marker.style.height = link.offsetHeight + 'px';
        marker.style.transform = `translateY(${link.offsetTop}px)`;
      }
    }

    if (newMode) {
      $('#hero').replaceChildren(h('div', { class: 'hero-text' },
        h('h1', { text: m.title }), h('p', { text: m.summary }), h('div', { class: 'chips' })));
      drawChips();
    }

    for (const tab of document.querySelectorAll('.tabs button')) {
      tab.setAttribute('aria-selected', String(tab.dataset.tab === at.tab));
      if (OWN_TABS.includes(tab.dataset.tab)) tab.hidden = mode()?.own !== tab.dataset.tab;
      if (ROUND_TABS.includes(tab.dataset.tab)) tab.hidden = Boolean(mode()?.show);
    }
    moveInk();
    drawView();
  }

  function moveInk() {
    const tab = $(`.tabs button[data-tab="${at.tab}"]`);
    const ink = $('.tabs .ink');
    if (!tab) return;
    ink.style.width = tab.offsetWidth + 'px';
    ink.style.transform = `translateX(${tab.offsetLeft}px)`;
  }

  function drawChips() {
    const box = $('#hero .chips');
    const m = mode();
    if (!box || !m) return; // the pages without a mode have none
    box.replaceChildren(
      m.active ? h('span', { class: 'chip accent' }, h('span', { class: 'live', text: 'Running now' })) : h('span', { class: 'chip' }, 'Not running'),
      m.show ? h('span', { class: 'chip accent' }, SHOW_STATUS) : h('span', { class: 'chip accent' }, 'Difficulty ', h('b', { text: m.presetName })),
      ...(m.show ? [] : [h('span', { class: 'chip' }, h('b', { text: String(m.attacks) }), ' attacks')]),
      h('span', { class: 'chip' }, h('b', { text: String(info.players.length) }), info.players.length === 1 ? ' player online' : ' players online'));
  }

  async function drawView() {
    const ticket = ++drawing;
    stopShowcase();
    const view = $('#view');
    view.replaceChildren(...[1, 2, 3].map(() => h('div', { class: 'skeleton', style: 'margin-bottom:14px' })));
    try {
      const builder = PAGES[at.mode] ? { badges, packs, updates }[at.mode]
        : { overview, difficulty, attacks, boss: () => boss(), sun, blood, oblivion, mobs, look, settings }[at.tab];
      const content = await builder();
      if (ticket !== drawing) return;
      // Restart the entrance animation
      view.style.animation = 'none';
      void view.offsetWidth;
      view.style.animation = '';
      view.replaceChildren(content);
      content.mounted?.();
    } catch (error) {
      if (ticket !== drawing) return;
      view.replaceChildren(h('div', { class: 'panel empty', text: error.message }));
    }
  }

  // ---------- Overview ----------

  function countUp(node, to) {
    const start = performance.now();
    const step = now => {
      const t = Math.min(1, (now - start) / 700);
      node.textContent = String(Math.round(to * (1 - Math.pow(1 - t, 3))));
      if (t < 1) requestAnimationFrame(step);
    };
    requestAnimationFrame(step);
  }

  async function overview() {
    const m = mode();
    const data = m.newAttacks || m.films ? await api('attacks?mode=' + m.id) : null;

    const tile = (label, value) => {
      const strong = h('strong', { text: typeof value === 'number' ? '0' : value });
      if (typeof value === 'number') countUp(strong, value);
      else strong.style.fontSize = '22px';
      return h('div', { class: 'panel tile' }, strong, h('small', { text: label }));
    };

    let stage;
    let mount = null;
    if (data) {
      const list = data.attacks.filter(a => a.dodge || a.film);
      const screen = h('div', { class: 'screen3d' });
      const name = h('strong');
      const how = h('small');
      let index = Math.floor(Math.random() * list.length);
      let waiting = false;
      let own = null;
      stage = h('div', { class: 'panel showcase' }, screen, h('footer', null,
        h('div', null, name, how),
        h('button', { class: 'btn small', onclick: () => show(index + 1) }, 'Next'),
        h('button', { class: 'btn primary small', onclick: () => preview(list[index]) }, 'Open')));

      async function show(next) {
        // The page may have moved on while this was waiting
        if (own !== showcase) return;
        index = (next + list.length) % list.length;
        waiting = true;
        const chosen = index;
        name.textContent = list[chosen].name;
        how.textContent = list[chosen].howTo;
        try {
          const seed = Math.floor(Math.random() * 1000);
          const recorded = await api(`preview?mode=${m.id}&id=${encodeURIComponent(list[chosen].id)}&seed=${seed}&dodge=1`);
          if (own === showcase && chosen === index) own.load(recorded);
        } catch (error) { fail(error); }
        if (chosen === index) waiting = false;
      }

      mount = () => {
        own = showcase = CCPreview.create(screen, {
          autoRotate: true,
          reframe: true,
          onTick: s => {
            if (!s.playing && !waiting && !modalOpen()) {
              waiting = true;
              setTimeout(() => show(index + 1), 900);
            }
          }
        });
        show(index);
      };
    } else {
      stage = h('div', { class: 'panel emblem' }, icon(m.icon));
    }

    const page = h('div', { class: 'overview' },
      h('div', null, stage),
      h('div', null,
        h('div', { class: 'tiles stagger' }, m.show ? tile('is there so far', SHOW_STATUS) : [
          tile('attacks', m.attacks),
          m.newAttacks ? tile('new dodge attacks', m.newAttacks) : null,
          tile('difficulty', m.presetName)]),
        h('div', { class: 'section-title' }, h('h2', { text: m.show ? 'What happens' : 'How to survive' })),
        h('ul', { class: 'survive stagger' }, m.survive.map((line, i) => h('li', { style: `--i:${i}`, text: line })))));
    page.mounted = mount;
    return page;
  }

  function stopShowcase() {
    showcase?.destroy();
    showcase = null;
  }

  // ---------- Difficulty ----------

  /** A rough 1 to 10 reading of how hard a set of knobs is. */
  function heat(v) {
    if (v.harmless) return 0;
    const lg = x => Math.log2(Math.max(0.2, x));
    const score = 1.6 * lg(v.damage) + lg(v.pace) + 0.7 * lg(v['at-once']) + lg(v.speed)
      - 1.4 * lg(v.warning) + 0.5 * lg(v.radius) + (v['max-tier'] - 3) * 0.4;
    return Math.max(1, Math.min(10, Math.round(5 + score * 1.25)));
  }

  function heatBar(values) {
    const level = heat(values);
    return h('div', { class: 'heat', title: level ? `Difficulty ${level} of 10` : 'No damage' },
      HEAT.map((colour, i) => h('i', { class: i < level ? 'on' : null, style: `--c:${colour};--n:${i}` })));
  }

  function knobText(knob, value) {
    return knob.kind === 'multiplier' ? '×' + tidy(Math.round(value * 100) / 100) : tidy(value);
  }

  async function difficulty() {
    const id = at.mode;
    let data = await api('mode?id=' + id);
    const root = h('div');
    const knobViews = new Map();
    const presetViews = new Map();

    function adopt(next) {
      data = next;
      const m = info.modes.find(x => x.id === id);
      const preset = data.presets.find(p => p.id === data.preset);
      m.preset = data.preset;
      m.presetName = preset ? preset.name : 'Custom';
      const link = $(`.mode-link[data-mode="${id}"] small`);
      if (link) railStatus(link, m);
      drawChips();
    }

    function refresh(next) {
      const rebuilt = JSON.stringify(next.presets) !== JSON.stringify(data.presets);
      adopt(next);
      if (rebuilt) { build(false); return; }
      for (const [key, show] of knobViews) show(data.knobs.find(k => k.key === key));
      for (const [presetId, node] of presetViews) node.classList.toggle('selected', presetId === data.preset);
    }

    const send = async (path, body) => {
      try {
        refresh(await api(path, body));
        return true;
      } catch (error) {
        fail(error);
        refresh(data);
        return false;
      }
    };

    function presetCard(preset, i) {
      const card = h('div', {
        class: 'preset' + (preset.id === data.preset ? ' selected' : ''), role: 'button', tabindex: '0', style: `--i:${i}`
      },
        h('h3', null, preset.name,
          preset.builtIn ? (preset.values.harmless ? h('span', { class: 'tag', text: 'Safe' }) : null)
            : h('span', null, h('span', { class: 'tag', text: 'Yours' }), ' ',
              h('button', { class: 'remove', title: 'Delete this preset', onclick: e => { e.stopPropagation(); remove(preset); } }, '✕'))),
        h('p', { text: preset.description || 'Saved from the panel.' }),
        heatBar(preset.values));
      const choose = async () => {
        if (await send('preset', { mode: id, id: preset.id })) {
          const node = presetViews.get(preset.id);
          node.classList.remove('burst');
          void node.offsetWidth;
          node.classList.add('burst');
          toast(`${mode().title} is now on ${preset.name}`);
        }
      };
      card.addEventListener('click', choose);
      card.addEventListener('keydown', e => {
        if (e.target === card && (e.key === 'Enter' || e.key === ' ')) { e.preventDefault(); choose(); }
      });
      presetViews.set(preset.id, card);
      return card;
    }

    function knobCard(knob, i) {
      const output = h('output');
      const set = value => send('knob', { mode: id, key: knob.key, value });
      const reset = h('button', { class: 'reset', title: 'Back to normal', onclick: () => set(knob.neutral) }, '↺');
      let control;
      let show;

      if (knob.kind === 'switch') {
        const box = h('input', { type: 'checkbox', disabled: !knob.applies, 'aria-label': knob.label });
        box.addEventListener('change', () => set(box.checked ? 1 : 0));
        control = h('label', { class: 'switch' }, box, h('i'));
        show = k => { box.checked = k.value >= 0.5; output.textContent = k.value >= 0.5 ? 'On' : 'Off'; };
      } else if (knob.kind === 'whole') {
        const names = knob.key === 'max-tier' ? ['Easy', 'Medium', 'All'] : null;
        const buttons = [];
        for (let v = knob.min; v <= knob.max; v++) {
          buttons.push(h('button', { disabled: !knob.applies, onclick: () => set(v) }, names ? names[v - knob.min] : String(v)));
        }
        control = h('div', { class: 'segments' }, buttons);
        show = k => {
          buttons.forEach((b, n) => b.classList.toggle('on', knob.min + n === k.value));
          output.textContent = names ? names[k.value - knob.min] : tidy(k.value);
        };
      } else {
        const range = h('input', {
          type: 'range', min: knob.min, max: knob.max, step: 0.05, disabled: !knob.applies, 'aria-label': knob.label
        });
        // Damage goes on past the end of its slider, so it can be typed as well
        const typed = knob.open ? h('input', {
          type: 'number', min: knob.min, step: 'any', disabled: !knob.applies, title: between(knob.min), 'aria-label': `${knob.label}, typed`
        }) : null;
        typed?.addEventListener('change', () => set(typed.value === '' ? knob.neutral : Number(typed.value)));
        const fill = () => range.style.setProperty('--fill', (range.value - knob.min) / (knob.max - knob.min) * 100 + '%');
        range.addEventListener('input', () => {
          fill();
          output.textContent = knobText(knob, Number(range.value));
          output.classList.add('bump');
          if (typed) typed.value = range.value;
        });
        range.addEventListener('change', () => { output.classList.remove('bump'); set(Number(range.value)); });
        control = typed ? h('div', { class: 'typed' }, range, typed) : range;
        show = k => {
          range.value = k.value;
          fill();
          output.textContent = knobText(knob, k.value);
          if (typed) typed.value = tidy(k.value);
        };
      }

      const card = h('div', { class: 'panel knob' + (knob.applies ? '' : ' off'), style: `--i:${i}` },
        h('header', null, h('strong', { text: knob.label }), output, reset),
        h('p', { text: knob.help }),
        control);
      const update = k => {
        show(k);
        card.classList.toggle('changed', Math.abs(k.value - k.neutral) > 0.001);
      };
      knobViews.set(knob.key, update);
      update(knob);
      return card;
    }

    function savePrompt() {
      const name = h('input', { type: 'text', maxlength: 40, placeholder: 'Friday night', style: 'width:100%' });
      const about = h('input', { type: 'text', maxlength: 200, placeholder: 'What it feels like (optional)', style: 'width:100%' });
      const save = async () => {
        if (!name.value.trim()) { name.classList.add('failed'); name.focus(); return; }
        if (await send('preset-save', { mode: id, name: name.value, description: about.value })) {
          closeModal();
          toast('Saved your preset');
        }
      };
      const form = h('form', { onsubmit: e => { e.preventDefault(); save(); } },
        h('h2', { text: 'Save these settings' }),
        h('p', { style: 'color:var(--muted);margin:8px 0 14px', text: 'Keeps every knob as it is now, so you can put any mode on it.' }),
        h('div', { style: 'display:grid;gap:10px' }, name, about,
          h('button', { class: 'btn primary', type: 'submit' }, 'Save preset')));
      openModal(form, { narrow: true });
      name.focus();
    }

    function remove(preset) {
      openModal(h('div', null,
        h('h2', { text: `Delete ${preset.name}?` }),
        h('p', { style: 'color:var(--muted);margin:10px 0 18px', text: 'Modes on it keep their settings and show as Custom.' }),
        h('div', { style: 'display:flex;gap:10px;justify-content:flex-end' },
          h('button', { class: 'btn', onclick: () => closeModal() }, 'Keep it'),
          h('button', { class: 'btn primary', onclick: async () => {
            closeModal();
            if (await send('preset-delete', { mode: id, id: preset.id })) toast('Preset deleted');
          } }, 'Delete'))), { narrow: true });
    }

    function build(animate) {
      knobViews.clear();
      presetViews.clear();
      const stagger = animate ? ' stagger' : '';
      const group = key => data.knobs.filter(k => k.group === key);
      const newStyle = group('dodge').some(k => k.applies);
      root.replaceChildren(
        h('div', { class: 'section-title' }, h('h2', { text: 'Presets' }),
          h('p', { text: 'One click. They change attacks, mobs and hazards, and never overwrite the mode\'s own files.' }),
          h('div', { class: 'right' }, h('button', { class: 'btn small', onclick: savePrompt }, 'Save current as preset'))),
        h('div', { class: 'presets' + stagger }, data.presets.map(presetCard)),
        h('div', { class: 'section-title' }, h('h2', { text: 'Fine tune' }), h('p', { text: 'Changes apply at once.' })),
        h('div', { class: 'knobs' + stagger }, group('all').map(knobCard)),
        h('div', { class: 'section-title' }, h('h2', { text: 'Dodge attacks' }),
          h('p', { text: newStyle ? 'For the new skill-based attacks.' : 'These only work on the new dodge attacks, which this mode does not have yet.' })),
        h('div', { class: 'knobs' + stagger }, group('dodge').map(knobCard)));
    }

    adopt(data);
    build(true);
    return root;
  }

  // ---------- Attacks ----------

  function switchFor(checked, onChange, label) {
    const box = h('input', { type: 'checkbox', checked, 'aria-label': label });
    box.addEventListener('change', () => onChange(box));
    const wrap = h('label', { class: 'switch' }, box, h('i'));
    wrap.addEventListener('click', e => e.stopPropagation());
    return wrap;
  }

  /** Buttons for a setting that is one of a few words; the first word stands for 0. */
  function wordButtons(words, chosen, pick) {
    const buttons = words.map((word, i) => h('button', { onclick: async () => { if (await pick(i)) show(i); } }, sentence(word)));
    const show = i => buttons.forEach((b, n) => b.classList.toggle('on', n === i));
    show(chosen);
    return h('div', { class: 'segments' }, buttons);
  }

  /** Several attacks as if they were one. A setting they do not agree on has a span instead of a value. */
  function together(attacks) {
    const same = values => values.every(v => v === values[0]);
    const modes = attacks.map(a => a.damageMode);
    return {
      every: true, name: `All ${attacks.length} simple attacks`, damageMode: same(modes) ? modes[0] : 'mixed',
      fields: attacks[0].fields.filter(f => attacks.every(a => a.fields.some(o => o.name === f.name))).map(f => {
        const values = attacks.map(a => a.fields.find(o => o.name === f.name).value);
        return Object.assign({}, f, same(values) ? {} : { value: null, span: [Math.min(...values), Math.max(...values)] });
      })
    };
  }

  /** What any attack does in the game while one range of damage counts for all of them. */
  function hitText(inGame, percent) {
    const [least, most] = inGame.all[percent ? 'percent' : 'amount']
      .map(n => tidy(Math.round(n * (percent ? inGame.percent : inGame.amount) * 10) / 10));
    return `${least} to ${most}${percent ? '% of health' : ' half hearts'}`;
  }

  /** The inputs of one attack, or of several together. told hears the server's answer once something is saved. */
  function fieldInputs(modeId, attack, inGame, told) {
    const send = (name, value) => attack.every
      ? api('simple-attacks', { mode: modeId, field: name, value })
      : api('attack', { mode: modeId, type: attack.type, id: attack.id, field: name, value });
    const save = async (field, value) => {
      const answer = await send(field.name, value);
      field.value = value;
      field.span = null;
      told?.(answer);
    };
    const written = field => field.span ? '' : tidy(field.value);
    const tried = (field, value) => save(field, value).then(() => true, error => { fail(error); return false; });

    const boxes = attack.fields.map(field => {
      const help = helpFor(field.help);
      if (field.words) {
        const label = h('span', { class: 'name', text: field.label });
        const onOff = field.words.length === 2 && field.words[1] === 'on';
        const box = onOff
          ? h('div', { class: 'field wide toggle' }, h('div', null, label, help), switchFor(field.value >= 0.5, async box => {
            if (!await tried(field, box.checked ? 1 : 0)) box.checked = !box.checked;
          }, field.label))
          : h('div', { class: 'field wide' }, label, wordButtons(field.words, field.span ? -1 : Math.round(field.value), i => tried(field, i)), help);
        return { field, label, box, tell: () => {} };
      }
      const input = h('input', {
        type: 'number', min: field.min, max: field.max ?? null, step: field.whole ? 1 : 'any', value: written(field),
        placeholder: field.span ? 'Each its own' : null, title: between(field.min, field.max)
      });
      // What a damage number does in the game once the difficulty is on it
      const hurts = inGame && (field.only || field.percentLabel);
      const note = hurts || field.span ? h('small', { class: 'ingame' }) : null;
      const tell = () => {
        if (!note) return;
        if (field.span) {
          note.textContent = `Now ${tidy(field.span[0])} to ${tidy(field.span[1])}`;
          return;
        }
        if (!hurts) {
          note.textContent = '';
          return;
        }
        const percent = (field.only || attack.damageMode) === 'percent';
        const scale = percent ? inGame.percent : inGame.amount;
        if (inGame.all && field.value > 0) {
          note.textContent = `Not used now: damage for all attacks is on, ${hitText(inGame, percent)}`;
          return;
        }
        note.textContent = scale
          ? `In game on ${mode().presetName}: ${tidy(Math.round(field.value * scale * 10) / 10)}${percent ? '% of health' : ' half hearts'}`
          : `In game on ${mode().presetName}: no damage`;
      };
      input.addEventListener('change', async () => {
        input.classList.remove('saved', 'failed');
        void input.offsetWidth;
        try {
          const value = Number(input.value);
          if (input.value === '') throw new Error('That needs a number');
          await save(field, value);
          tell();
          input.classList.add('saved');
        } catch (error) {
          input.value = written(field);
          input.classList.add('failed');
          fail(error);
        }
      });
      const label = h('label', { text: field.label });
      const box = h('div', { class: 'field' }, label, input, help, note);
      tell();
      return { field, label, box, tell };
    });
    // What makes the attack what it is comes first, then the rest
    const inOrder = () => {
      const first = boxes.filter(b => b.field.first).map(b => b.box);
      const rest = boxes.filter(b => !b.field.first).map(b => b.box);
      return first.length ? [...first, h('h4', { class: 'wide', text: 'Everything else' }), ...rest] : rest;
    };
    if (!attack.damageMode) return inOrder();

    const choices = [['amount', 'Set amount'], ['percent', '% of health']].map(([mode, text]) => {
      const button = h('button', { onclick: async () => {
        try {
          const answer = await send('damage-mode', mode);
          attack.damageMode = mode;
          show();
          told?.(answer);
          toast(`${attack.name}: damage is ${mode === 'amount' ? 'a set amount' : 'a share of health'}`);
        } catch (error) {
          fail(error);
        }
      } }, text);
      return { mode, button };
    });
    // Only the numbers that count in the chosen way are shown
    const show = () => {
      choices.forEach(c => c.button.classList.toggle('on', c.mode === attack.damageMode));
      boxes.forEach(({ field, label, box, tell }) => {
        box.hidden = Boolean(field.only) && attack.damageMode !== 'mixed' && field.only !== attack.damageMode;
        label.textContent = attack.damageMode === 'percent' && field.percentLabel ? field.percentLabel : field.label;
        tell();
      });
    };
    show();
    const choice = h('div', { class: 'field wide' }, h('label', { text: 'Damage is' }),
      h('div', { class: 'segments' }, choices.map(c => c.button)),
      h('small', { class: 'help', text: 'A set amount takes the same half hearts from everyone; % of health takes more from players with more hearts.' }));
    return [choice, ...inOrder()];
  }

  function enableSwitch(modeId, attack, node) {
    return switchFor(attack.enabled, async box => {
      try {
        await api('attack', { mode: modeId, type: attack.type, id: attack.id, field: 'enabled', value: box.checked });
        attack.enabled = box.checked;
        node().classList.toggle('disabled', !box.checked);
        toast(`${attack.name} ${box.checked ? 'on' : 'off'}`);
      } catch (error) {
        box.checked = !box.checked;
        fail(error);
      }
    }, `Use ${attack.name}`);
  }

  /** How often simple attacks come in a mode, in plain words. */
  const SIMPLE = { 'director.simple-per-dodge': 'How many per dodge attack', 'simple.at-once': 'Most at once' };

  async function attacks() {
    const id = at.mode;
    const data = await api('attacks?mode=' + id);
    const all = data.attacks;
    const sets = { BLOCK_DISPLAY: 'Block display', DODGE: 'Dodge', ENVIRONMENTAL: 'Environmental',
      MODEL_ENGINE: 'ModelEngine', UNIQUE: 'Unique',
      CLASSIC: 'Simple' };
    const group = a => a.category || a.type;
    let filter = 'all';
    let term = '';
    let limit = 60;

    const cards = h('div', { class: 'cards' });
    const rows = h('div', { class: 'rows' });
    const more = h('div', { class: 'more' });
    const count = h('span', { class: 'count' });

    function card(attack, i) {
      let node;
      const fields = h('div', { class: 'fields' });
      const facts = attack.facts ? h('ul', { class: 'facts' }) : null;
      const tell = lines => {
        attack.facts = lines;
        facts.replaceChildren(...lines.map(line => h('li', { text: line })));
      };
      if (facts) tell(attack.facts);
      const tune = h('button', { class: 'btn small', onclick: () => {
        if (!fields.childElementCount) fields.append(...fieldInputs(id, attack, data.inGame, facts && (answer => {
          tell(answer.facts);
          drawShared();
        })));
        node.classList.toggle('open');
      } }, 'Tune');
      node = h('div', { class: 'panel attack' + (attack.enabled ? '' : ' disabled'), style: `--i:${i}` },
        h('header', null, h('h3', { text: attack.name }), enableSwitch(id, attack, () => node)),
        h('p', { text: attack.howTo }),
        facts,
        h('div', { class: 'moves' },
          (attack.moves || []).map(move => h('span', { class: 'move', style: `--c:${MOVES[move][1]}`, text: MOVES[move][0] })),
          attack.harmless ? h('span', { class: 'move', style: '--c:#f6cf3e', text: 'Helper' }) : null,
          attack.tag ? h('span', { class: 'move', style: '--c:var(--accent)', text: attack.tag }) : null,
          attack.tier ? h('span', { class: 'tier', title: ['Easy', 'Medium', 'Hard'][attack.tier - 1] },
            [1, 2, 3].map(n => h('i', { class: n <= attack.tier ? 'on' : null }))) : null),
        h('footer', null,
          attack.live ? h('button', { class: 'btn primary small', onclick: () => tryOut(attack) }, icon('play'), 'Try it')
            : h('button', { class: 'btn primary small', onclick: () => preview(attack) }, icon('play'), 'Preview'),
          tune),
        h('div', { class: 'drawer' }, h('div', null, fields)));
      return node;
    }

    function row(attack) {
      let node;
      const fields = h('div', { class: 'fields' });
      const header = h('header', { tabindex: '0', role: 'button' },
        icon('chev', 'chev'), h('strong', { text: attack.name, title: attack.howTo || attack.id }),
        h('small', { text: TYPES[attack.type] || attack.type }), enableSwitch(id, attack, () => node));
      const toggle = () => {
        if (!fields.childElementCount) fields.append(...fieldInputs(id, attack, data.inGame));
        node.classList.toggle('open');
      };
      header.addEventListener('click', toggle);
      header.addEventListener('keydown', e => {
        if (e.target === header && (e.key === 'Enter' || e.key === ' ')) { e.preventDefault(); toggle(); }
      });
      node = h('div', { class: 'panel row' + (attack.enabled ? '' : ' disabled') }, header,
        h('div', { class: 'drawer' }, h('div', null, fields)));
      return node;
    }

    function list(animate) {
      simple.hidden = filter !== 'CLASSIC';
      const found = all.filter(a => (filter === 'all' || group(a) === filter)
        && (!term || a.name.toLowerCase().includes(term) || a.id.includes(term)));
      const seen = a => a.dodge || a.film || a.live;
      const fresh = found.filter(seen);
      const others = found.filter(a => !seen(a));
      cards.className = 'cards' + (animate ? ' stagger' : '');
      cards.replaceChildren(...fresh.map(card));
      cards.hidden = !fresh.length;
      rows.replaceChildren(...others.slice(0, limit).map(row));
      rows.hidden = !others.length;
      more.replaceChildren(others.length > limit
        ? h('button', { class: 'btn', onclick: () => { limit += 120; list(false); } }, `Show more (${others.length - limit} left)`)
        : '');
      count.textContent = found.length + (found.length === 1 ? ' attack' : ' attacks');
      if (!found.length) {
        rows.hidden = false;
        rows.replaceChildren(h('div', { class: 'panel empty', text: all.length ? 'Nothing matches that.' : 'This mode has no attacks.' }));
      }
    }

    const choices = [['all', 'All']];
    for (const [key, label] of Object.entries(Object.assign({}, sets, { BOSS: 'Boss' }))) {
      const total = all.filter(a => group(a) === key && !a.harmless).length;
      // Where there are dodge attacks all five sets are listed, so an empty one can be seen
      if (total || key in sets && all.some(a => a.dodge)) choices.push([key, `${label} ${total}`]);
    }
    const filters = choices.length < 3 ? null : h('div', { class: 'filters' }, choices.map(([key, label]) =>
      h('button', { class: key === filter ? 'on' : null, onclick: e => {
        filter = key;
        limit = 60;
        for (const b of filters.children) b.classList.toggle('on', b === e.currentTarget);
        list(true);
      } }, label)));

    const search = h('input', { type: 'search', placeholder: 'Search attacks', 'aria-label': 'Search attacks' });
    let wait;
    search.addEventListener('input', () => {
      clearTimeout(wait);
      wait = setTimeout(() => { term = search.value.trim().toLowerCase(); limit = 60; list(false); }, 120);
    });

    cards.addEventListener('pointermove', e => {
      const over = e.target.closest('.attack');
      if (!over) return;
      const box = over.getBoundingClientRect();
      over.style.setProperty('--mx', e.clientX - box.left + 'px');
      over.style.setProperty('--my', e.clientY - box.top + 'px');
    });

    const modeSettings = (await api('settings?mode=' + id)).settings;

    /** One range of damage for every attack of the mode. */
    function damageForAll() {
      const mine = Object.fromEntries(modeSettings.filter(s => s.path.startsWith('damage-for-all.'))
        .map(s => [s.path.slice('damage-for-all.'.length), s]));
      if (!mine.enabled || !all.length) return null;
      const box = h('div', { class: 'panel simple-all for-all' });
      const save = async (setting, value) => {
        try {
          await api('setting', { mode: id, path: setting.path, value });
          setting.value = value;
          // The notes on the attacks below say what counts now
          const fresh = await api('attacks?mode=' + id);
          fresh.attacks.forEach((a, i) => Object.assign(all[i], a));
          delete data.inGame.all;
          Object.assign(data.inGame, fresh.inGame);
          list(false);
          if (classics.length) drawShared();
          show();
          return true;
        } catch (error) {
          fail(error);
          return false;
        }
      };
      const number = (name, label) => numberField(label, mine[name].value, 0, null, v => save(mine[name], v)).node;
      const now = h('p', { class: 'now' });
      const fields = h('div', { class: 'fields' },
        number('amount-min', 'Set amount: from (half hearts)'), number('amount-max', 'Set amount: up to (half hearts)'),
        number('percent-min', '% of health: from'), number('percent-max', '% of health: up to'));
      const show = () => {
        const on = mine.enabled.value;
        box.classList.toggle('off', !on);
        now.textContent = !on || !data.inGame.all ? 'Off: every attack does its own damage.'
          : `In game on ${mode().presetName}: attacks with a set amount do ${hitText(data.inGame, false)}, attacks in % do ${hitText(data.inGame, true)}.`;
      };
      box.append(
        h('header', null, h('h3', { text: 'Damage for all attacks' }), switchFor(mine.enabled.value, async b => {
          if (!await save(mine.enabled, b.checked)) b.checked = !b.checked;
        }, 'Damage for all attacks')),
        h('p', { text: (id === 'bloodnight'
          ? 'Every hit of the giant does a random amount between these numbers, whatever its attacks are set to. The difficulty and the damage for each part of the night count on top.'
          : 'Every hit of every attack does a random amount between these numbers. Bosses, mobs, lava and the like keep their own.')
          + ' Attacks that do a set amount use the first two, attacks in % of health the other two.' }),
        now, fields);
      show();
      return box;
    }

    // What counts for every simple attack of the mode at once, above their own cards
    const simple = h('div', { class: 'panel simple-all', hidden: true });
    const classics = all.filter(a => a.category === 'CLASSIC');
    const sharedFields = h('div', { class: 'fields' });
    /** The server's answer to a change of all of them: every attack as it now is. */
    const adopt = answer => {
      const byId = new Map(answer.attacks.map(a => [a.type + a.id, a]));
      for (const a of classics) Object.assign(a, byId.get(a.type + a.id));
      list(false);
    };
    function drawShared() {
      sharedFields.replaceChildren(...fieldInputs(id, together(classics), data.inGame, adopt));
    }
    if (classics.length) {
      const often = modeSettings.filter(s => SIMPLE[s.path]);
      const reset = () => openModal(h('div', null,
        h('h2', { text: `Put all ${classics.length} back to how they came?` }),
        h('p', { style: 'color:var(--muted);margin:10px 0 18px',
          text: 'Damage, radius, ticks between hits and everything else about these attacks goes back to what each one came with. This also undoes what you set on single ones.' }),
        h('div', { style: 'display:flex;gap:10px;justify-content:flex-end' },
          h('button', { class: 'btn', onclick: () => closeModal() }, 'Keep mine'),
          h('button', { class: 'btn primary', onclick: async () => {
            closeModal();
            try {
              adopt(await api('simple-attacks-reset', { mode: id }));
              drawShared();
              toast('Simple attacks are back to how they came');
            } catch (error) { fail(error); }
          } }, 'Put them back'))), { narrow: true });
      simple.append(
        h('header', null, h('h3', { text: 'All simple attacks' }),
          h('button', { class: 'btn small ghost', onclick: reset }, 'Back to how they came')),
        h('p', { text: `Something appears, stays, and hurts everyone within its radius every so many ticks. What you set here is written to all ${classics.length} of them in this mode. Tune on a card changes just that one.` }),
        h('div', { class: 'look-rows' }, often.map(setting => h('div', { class: 'look-row' },
          h('label', null, h('strong', { text: SIMPLE[setting.path] }), h('small', { text: setting.help })),
          settingControl(id, setting, () => {})))),
        sharedFields);
      drawShared();
    }

    list(true);
    return h('div', null, damageForAll(), h('div', { class: 'toolbar' }, search, filters, count), simple, cards, rows, more);
  }

  // ---------- Boss ----------

  /**
   * Where a value is on its slider, 0 to 1, and which value is there. What is usual sits around the middle, or else the numbers
   * people want would all be squeezed together at one end.
   */
  function slide(min, max, usual) {
    const share = (usual - min) / (max - min);
    const bend = share <= 0 ? 2 : share >= 1 ? 1 : Math.max(0.4, Math.log(share) / Math.log(0.5));
    return {
      at: value => Math.pow(Math.max(0, Math.min(1, (value - min) / (max - min))), 1 / bend),
      value: at => at <= 0 ? min : at >= 1 ? max : min + (max - min) * Math.pow(at, bend)
    };
  }

  /** The two digits of a number that say the most: what somebody would pick. */
  function neat(value) {
    const step = Math.pow(10, Math.floor(Math.log10(Math.max(Math.abs(value), 0.01))) - 1);
    return Number(tidy(Math.round(value / step) * step));
  }

  /** `more` has what else belongs to a group, by its name: `rows` inside of it and `panels` after it. `finds` puts a search field on top. */
  async function boss(more = {}, opened = 3, finds = false) {
    const id = at.mode;
    let data = await api('boss?mode=' + id);
    const notes = [];

    /** What a damage number comes to on the chosen difficulty. */
    const inGame = value => data.damageScale
      ? `In game on ${mode().presetName}: ${tidy(Math.round(value * data.damageScale * 10) / 10)} half hearts`
      : `In game on ${mode().presetName}: no damage`;

    async function save(field, value) {
      try {
        data = await api('boss-setting', { mode: id, path: field.path, value });
        field.value = value;
        toast(`Saved: ${field.label}`);
        return true;
      } catch (error) {
        fail(error);
        return false;
      }
    }

    function control(field) {
      if (field.kind === 'switch') {
        return switchFor(field.value, async box => {
          if (!await save(field, box.checked)) box.checked = !box.checked;
        }, field.label);
      }
      // Ticks are shown as seconds and shares as percents
      const scale = field.kind === 'ticks' ? 1 / 20 : field.kind === 'share' ? 100 : 1;
      const shown = value => tidy(value * scale);
      const whole = field.kind === 'whole' || field.kind === 'ticks';
      const input = h('input', {
        type: 'number', min: shown(field.min), max: field.max == null ? null : shown(field.max), step: field.kind === 'whole' ? 1 : 'any',
        value: shown(field.value), title: between(field.min * scale, field.max == null ? null : field.max * scale), 'aria-label': field.label
      });
      // Some shares can be as big as somebody likes. Whoever wants more than the slider has types it
      const most = field.max ?? (field.kind === 'share' ? (field.usual < 1 ? 1 : 3) : null);
      const slider = most == null || field.usual === undefined ? null : sliderFor(wanted => { input.value = shown(wanted); });
      const reset = field.usual === undefined ? null
        : h('button', { class: 'reset', title: `Back to the usual ${shown(field.usual)}`, 'aria-label': `${field.label}, back to usual`, onclick: () => put(field.usual) }, '↺');
      const follow = () => {
        input.value = shown(field.value);
        slider?.show(field.value);
        reset?.classList.toggle('idle', Math.abs(field.value - field.usual) < 1e-9);
      };

      async function put(wanted) {
        input.classList.remove('saved', 'failed');
        void input.offsetWidth;
        input.classList.add(await save(field, wanted) ? 'saved' : 'failed');
        follow();
        notes.forEach(tell => tell());
      }

      /** `moved` hears each value while it is still being chosen. */
      function sliderFor(moved) {
        // Every value of its own when there are only a few
        const few = whole && most - field.min <= 60;
        const way = slide(field.min, most, field.usual);
        const node = h('input', { type: 'range', min: few ? field.min : 0, max: few ? most : 1000, step: 1, 'aria-label': field.label });
        const fill = () => node.style.setProperty('--fill', (node.value - node.min) / (node.max - node.min) * 100 + '%');
        const chosen = () => {
          if (few) return Number(node.value);
          const share = node.value / 1000;
          if (Math.abs(share - way.at(field.usual)) < 0.015) return field.usual;
          const value = Math.max(field.min, Math.min(most, neat(way.value(share) * scale) / scale));
          return whole ? Math.round(value) : value;
        };
        node.addEventListener('input', () => { fill(); moved(chosen()); });
        node.addEventListener('change', () => put(chosen()));
        return { node, show: value => { node.value = few ? value : Math.round(way.at(value) * 1000); fill(); } };
      }

      input.addEventListener('change', () => {
        if (input.value === '') { input.value = shown(field.value); return; }
        const wanted = Number(input.value) / scale;
        put(field.kind === 'ticks' ? Math.round(wanted) : wanted);
      });
      follow();
      return [reset, slider?.node, input];
    }

    function row(field) {
      const unit = field.kind === 'ticks' ? ' (seconds)' : field.kind === 'share' ? ' (%)' : '';
      let note = null;
      if (field.kind === 'damage') {
        note = h('small', { class: 'ingame' });
        const tell = () => { note.textContent = inGame(field.value); };
        notes.push(tell);
        tell();
      }
      return h('div', { class: 'setting' },
        h('div', null, h('strong', { text: field.label + unit }),
          field.help ? h('p', { class: 'all', text: field.help }) : null, note),
        h('div', { class: 'control' + (field.kind === 'switch' ? '' : ' sliding') }, control(field)));
    }

    const groups = new Map();
    for (const field of data.fields) {
      if (!groups.has(field.group)) groups.set(field.group, []);
      groups.get(field.group).push(field);
    }
    const panels = [...groups].flatMap(([name, fields], i) => {
      const { rows = [], panels = [] } = more[name] || {};
      return [groupPanel(name, String(fields.length + rows.length), i, i < opened, [rows, fields.map(row)]), ...panels];
    });

    const now = data.now
      ? `It is up right now with ${Math.ceil(data.now.health).toLocaleString('en-US')} of ${Math.round(data.now.max).toLocaleString('en-US')} health. `
      : '';
    const list = h('div', { class: 'stagger' }, panels);
    return h('div', null,
      finds ? searchFor(list) : null,
      h('div', { class: 'panel empty', style: 'margin-bottom:14px;padding:14px 18px;text-align:left', text: now + data.note }),
      list);
  }

  /** A field that only leaves those settings in a list of groups that have what is typed in their name, their help or the name of their group. */
  function searchFor(list) {
    const groups = [...list.children].map(node => {
      const name = node.querySelector('h3').textContent.toLowerCase();
      return { node, name, rows: [...node.querySelectorAll('.setting')].map(row => ({ row, text: `${name} ${row.firstChild.textContent.toLowerCase()}` })) };
    });
    const all = groups.reduce((sum, group) => sum + group.rows.length, 0);
    const count = h('span', { class: 'count', text: `${all} settings` });
    const nothing = h('div', { class: 'panel empty', hidden: true, text: 'Nothing matches that.' });
    const search = h('input', { type: 'search', placeholder: 'Search settings', 'aria-label': 'Search settings' });
    list.append(nothing);
    // Those that were open before are open again after it
    let open = null;

    function find() {
      const words = search.value.toLowerCase().split(/\s+/).filter(Boolean);
      const has = text => words.every(word => text.includes(word));
      open ||= groups.filter(group => group.node.classList.contains('open'));
      list.classList.remove('stagger');
      list.classList.toggle('finding', words.length > 0);
      let found = 0;
      for (const group of groups) {
        const before = found;
        for (const { row, text } of group.rows) {
          row.hidden = !has(text);
          if (!row.hidden) found++;
        }
        // A heading inside of a group goes with what stands under it
        for (const heading of group.node.querySelectorAll('h4')) {
          let next = heading.nextElementSibling;
          while (next?.hidden) next = next.nextElementSibling;
          heading.hidden = !next || next.matches('h4');
        }
        group.node.hidden = found === before && !has(group.name);
        group.node.classList.toggle('open', words.length ? found > before : open.includes(group));
      }
      count.textContent = words.length ? `${found} of ${all} settings` : `${all} settings`;
      nothing.hidden = groups.some(group => !group.node.hidden);
      if (!words.length) open = null;
    }

    let wait;
    search.addEventListener('input', () => {
      clearTimeout(wait);
      wait = setTimeout(find, 150);
    });
    return h('div', { class: 'toolbar' }, search, count);
  }

  /** A panel that opens and closes with a click on its name. */
  function groupPanel(name, count, i, open, content) {
    const small = h('small', { text: count });
    const node = h('div', { class: 'panel group' + (open ? ' open' : ''), style: `--i:${i}` });
    const header = h('header', { tabindex: '0', role: 'button' }, icon('chev', 'chev'), h('h3', { text: name }), small);
    const toggle = () => node.classList.toggle('open');
    header.addEventListener('click', toggle);
    header.addEventListener('keydown', e => {
      if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); toggle(); }
    });
    node.append(header, h('div', { class: 'drawer' }, h('div', null, content)));
    node.count = text => { small.textContent = text; };
    return node;
  }

  // ---------- Tables and lists ----------

  const itemName = name => sentence(name.toLowerCase().replaceAll('_', ' ').trim());

  /** The tables of a mode as the server has them. Each change is sent on its own, and the answer says what is in that table now. */
  function tablesOf(path, id, tables) {
    return {
      tables,
      change: async (key, body, done) => {
        try {
          tables[key] = (await api(path, Object.assign({ mode: id, table: key }, body)))[key];
          if (done) toast(done);
          return true;
        } catch (error) {
          fail(error);
          return false;
        }
      }
    };
  }

  // Every name the game knows, fetched when somebody first wants to add one
  let known = null;
  async function suggest(list, kind) {
    if (list.childElementCount) return;
    try {
      known = known || api('sun-names');
      list.replaceChildren(...(await known)[kind].map(name => h('option', { value: name.toLowerCase() })));
    } catch { known = null; }
  }

  /** Asks before it puts a table back. */
  function resetButton(putBack) {
    return h('button', { class: 'btn small ghost', onclick: () => openModal(h('div', null,
      h('h2', { text: 'Put this back to how it came?' }),
      h('p', { style: 'color:var(--muted);margin:10px 0 18px', text: 'What you added goes away, and what you changed or removed comes back.' }),
      h('div', { style: 'display:flex;gap:10px;justify-content:flex-end' },
        h('button', { class: 'btn', onclick: () => closeModal() }, 'Keep mine'),
        h('button', { class: 'btn primary', onclick: () => { closeModal(); putBack(); } }, 'Put it back'))), { narrow: true }) }, 'Back to how it came');
  }

  /**
   * One table of blocks or items. `columns` are its numbers: key, label, lowest, highest, what one is worth on the page, and
   * what a new row starts with.
   */
  function numberTable(from, key, title, about, kind, columns, facts, order) {
    const list = h('div', { class: 'list-rows' + (columns.length > 1 ? ' wide' : '') });
    const names = h('datalist', { id: 'names-' + key });
    const empty = h('p', { class: 'list-empty', text: 'Nothing is in this table.' });
    let term = '';

    const numbers = row => Object.fromEntries(columns.map(c => [c.key, row[c.key]]));

    function rowNode(row) {
      const small = h('small');
      const bar = h('i', { class: 'strength' });
      const tell = () => {
        const { text, share } = facts(row);
        small.textContent = text;
        bar.style.setProperty('--w', Math.round(share * 100) + '%');
      };
      tell();
      const inputs = columns.map(c => numberField(c.label, row[c.key] * c.scale, c.min, c.max, async wanted => {
        if (!await from.change(key, Object.assign({ action: 'set', name: row.name }, numbers(row), { [c.key]: wanted / c.scale }),
          `Saved: ${itemName(row.name)}`)) return false;
        row[c.key] = wanted / c.scale;
        tell();
        return true;
      }, c.step).node);
      return h('div', { class: 'list-row' + (row.known === false ? ' unknown' : '') }, bar,
        h('div', { class: 'what' }, h('strong', { text: itemName(row.name), title: row.name }), small),
        inputs,
        h('button', { class: 'remove', title: 'Take it out of the table', onclick: async () => {
          if (await from.change(key, { action: 'remove', name: row.name }, `Removed ${itemName(row.name)}`)) draw();
        } }, '✕'));
    }

    function draw() {
      const rows = [...from.tables[key]].sort(order).filter(row => !term || itemName(row.name).toLowerCase().includes(term));
      list.replaceChildren(...rows.map(rowNode));
      empty.hidden = rows.length > 0;
      empty.textContent = term ? 'Nothing matches that.' : 'Nothing is in this table.';
      node?.count(String(from.tables[key].length));
    }

    const search = h('input', { type: 'search', placeholder: 'Search this table', 'aria-label': 'Search ' + title });
    search.addEventListener('input', () => { term = search.value.trim().toLowerCase(); draw(); });
    const name = h('input', { type: 'text', list: names.id, maxlength: 60, placeholder: kind === 'items' ? 'Item' : kind === 'blocks' ? 'Block' : 'Block, or a name with *', 'aria-label': 'Name' });
    name.addEventListener('focus', () => suggest(names, kind === 'items' ? 'items' : 'blocks'));
    const fresh = columns.map(c => h('input', { type: 'number', min: c.min, max: c.max, step: c.step || 'any', value: c.start, title: c.label, 'aria-label': c.label }));
    const add = async () => {
      if (!name.value.trim()) { name.focus(); return; }
      const row = Object.fromEntries(columns.map((c, n) => [c.key, Number(fresh[n].value) / c.scale]));
      if (!await from.change(key, Object.assign({ action: 'set', name: name.value }, row), 'Added to the table')) return;
      name.value = '';
      draw();
    };
    name.addEventListener('keydown', e => { if (e.key === 'Enter') add(); });

    const node = groupPanel(title, String(from.tables[key].length), 2, false, h('div', { class: 'list-box' },
      h('p', { text: about }),
      h('div', { class: 'toolbar' }, search, resetButton(async () => {
        if (await from.change(key, { action: 'reset' }, 'The table is back to how it came')) draw();
      })),
      list, empty,
      h('div', { class: 'list-add' }, name, names,
        columns.map((c, n) => h('label', null, h('span', { text: c.label }), fresh[n])),
        h('button', { class: 'btn primary small', onclick: add }, 'Add'))));
    draw();
    return node;
  }

  /** A list of texts. `blank` is what stands in the place of an empty one, `sign` before each, and `without` when there are none. */
  function textList(from, key, title, about, { blank = '', sign = '', without = 'Nothing is in this list.', add: adds = 'New one' } = {}) {
    const list = h('div', { class: 'word-rows' });
    const empty = h('p', { class: 'list-empty' });
    let term = '';

    function rowNode(text, i) {
      let kept = text;
      const input = h('input', { type: 'text', value: text, maxlength: 80, placeholder: blank, 'aria-label': `${title}, ${i + 1}` });
      const node = h('div', { class: 'word' }, sign ? h('span', { text: sign }) : null, input,
        h('button', { class: 'remove', title: 'Take it out of the list', onclick: async () => {
          if (await from.change(key, { action: 'remove', name: kept })) draw();
        } }, '✕'));
      const tell = () => node.classList.toggle('loud', !sign && kept !== '' && kept.replace('%player%', '') === kept.replace('%player%', '').toUpperCase());
      input.addEventListener('change', async () => {
        input.classList.remove('saved', 'failed');
        void input.offsetWidth;
        const wanted = input.value;
        if (!await from.change(key, { action: 'change', name: kept, to: wanted })) {
          input.value = kept;
          input.classList.add('failed');
          return;
        }
        // The same text can be there twice, and then it may have been the other one that has changed
        if (from.tables[key][i].toLowerCase() !== wanted.trim().toLowerCase()) { draw(); return; }
        kept = input.value = from.tables[key][i];
        input.classList.add('saved');
        tell();
      });
      tell();
      return node;
    }

    function draw() {
      const rows = from.tables[key].map((text, i) => [text, i]).filter(([text]) => !term || text.toLowerCase().includes(term));
      list.replaceChildren(...rows.map(([text, i]) => rowNode(text, i)));
      empty.hidden = rows.length > 0;
      empty.textContent = term ? 'Nothing matches that.' : without;
      node?.count(String(from.tables[key].length));
    }

    const search = h('input', { type: 'search', placeholder: 'Search this list', 'aria-label': 'Search ' + title });
    search.addEventListener('input', () => { term = search.value.trim().toLowerCase(); draw(); });
    const fresh = h('input', { type: 'text', maxlength: 80, placeholder: adds, 'aria-label': adds });
    const add = async () => {
      if (!await from.change(key, { action: 'add', name: fresh.value }, 'Added to the list')) return;
      fresh.value = '';
      draw();
    };
    fresh.addEventListener('keydown', e => { if (e.key === 'Enter') add(); });

    const node = groupPanel(title, String(from.tables[key].length), 2, false, h('div', { class: 'list-box' },
      h('p', { text: about }),
      h('div', { class: 'toolbar' }, search, resetButton(async () => {
        if (await from.change(key, { action: 'reset' }, 'The list is back to how it came')) draw();
      })),
      list, empty,
      h('div', { class: 'list-add' }, fresh, h('button', { class: 'btn primary small', onclick: add }, 'Add'))));
    draw();
    return node;
  }

  /** A setting that is no number, with a name of its own instead of what the file calls it. */
  function namedSetting(id, setting, label, help, wide) {
    return h('div', { class: 'setting' + (wide ? ' wide' : '') },
      h('div', null, h('strong', { text: label }), help ? h('p', { class: 'all', text: help }) : null),
      settingControl(id, setting));
  }

  // ---------- Sun ----------

  /** What is words or a color instead of a number. The file says what each one does. */
  const SUN_WORDS = {
    'prepare.title-text': 'Title when preparing begins', 'prepare.countdown-text': 'Countdown on the action bar',
    'song.sound-id': 'Song', 'song.prepare-sound-id': 'Music while preparing', 'last-minute.lamps-color': 'Lamps in the last minute',
    'last-minute.world-color': 'World in the last minute', 'last-minute.fog-color': 'Fog in the last minute',
    'last-minute.glow-color': 'Horizon in the last minute'
  };

  async function sun() {
    const id = at.mode;
    const [tables, settings] = await Promise.all([api('sun-tables?mode=' + id), api('settings?mode=' + id)]);
    const words = settings.settings.filter(s => SUN_WORDS[s.path]);
    const from = tablesOf('sun-table', id, tables);

    const blocks = numberTable(from, 'blocks', 'How long each block lasts',
      'Seconds in full morning sun until a block is ash. A * stands for anything: *_planks is every kind of planks, and a full name counts before one with a star. All blocks of one row are the same kind to the sun, so mixing them in a wall does not help.',
      'stars', [{ key: 'seconds', label: 'Seconds', min: 0.5, max: 3600, scale: 1, start: 15 }],
      row => ({ text: row.name.includes('*') ? (row.blocks === 1 ? '1 block' : `${row.blocks} blocks`) : row.blocks ? '' : 'Not a block of the game',
        share: Math.min(1, Math.sqrt(row.seconds / 100)) }),
      (a, b) => a.seconds - b.seconds || a.name.localeCompare(b.name));
    const supply = (key, title, about) => numberTable(from, key, title,
      about + ' Least and Most are how many of it there can be, and Chance is how often it is there at all.', 'items', [
      { key: 'least', label: 'Least', min: 1, max: 640, scale: 1, step: 1, start: 1 },
      { key: 'most', label: 'Most', min: 1, max: 640, scale: 1, step: 1, start: 1 },
      { key: 'chance', label: 'Chance (%)', min: 1, max: 100, scale: 100, start: 100 }
    ], row => ({ text: row.known === false ? 'Not an item of the game' : '', share: row.chance }),
      (a, b) => b.chance - a.chance || a.name.localeCompare(b.name));

    return boss({
      'Blocks in the sun': { panels: [blocks] },
      Supplies: { panels: [
        supply('crate', 'What is in a crate', 'Each crate rolls every row by itself. Water bottles, milk and potions cool players down and cure sun sickness.'),
        supply('kit', 'What is in the kit', 'Everybody gets this when preparing begins, if the kit is turned on above.')] },
      'The last minute': { panels: [groupPanel('Words and colors', String(words.length), 9, false, words.map(s => namedSetting(id, s, SUN_WORDS[s.path], s.help)))] }
    }, 1);
  }

  // ---------- Oblivion ----------

  /** So far all of it is numbers and switches. Its texts are on the settings tab. */
  async function oblivion() {
    return boss();
  }

  // ---------- Blood Night ----------

  /** What the screen says in very big letters. */
  const SHOUTS = { 'words.found': 'When it comes out of the ground behind somebody', 'words.grip': 'When somebody has got away from it in the chase' };
  /** Under which heading the sounds stand, by the first part of their names. The others are the songs and the screams. */
  const SOUND_KINDS = { giant: 'Its body', heart: 'Blood hearts', eye: 'Red eyes', scares: 'Frights', spotted: 'Frights',
    veins: 'Veins, threads and moonbeams', thread: 'Veins, threads and moonbeams', moonbeam: 'Veins, threads and moonbeams',
    body: 'What gives players away', wind: 'What gives players away' };
  const SONGS = 'Songs, screams and the teleport';
  /** What the file says about every sound that comes from somewhere. Here that is said once for all of them. */
  const SOUND_HELP = ' "name blocks pitch"';
  /** Is this setting on the Blood Night tab, although it is no number? */
  const isBloodText = path => path === 'world' || path.startsWith('sounds.') || path in SHOUTS;

  async function blood() {
    const id = at.mode;
    const [tables, settings] = await Promise.all([api('blood-tables?mode=' + id), api('settings?mode=' + id)]);
    const from = tablesOf('blood-table', id, tables);
    const texts = settings.settings.filter(s => isBloodText(s.path));

    const world = texts.find(s => s.path === 'world');
    const worlds = [['', `The main world (${tables.worlds[0]})`], ...tables.worlds.map(name => [name, name])];
    if (world && !worlds.some(([name]) => name === world.value)) worlds.push([world.value, `${world.value} (not there)`]);

    const sounds = new Map([SONGS, ...new Set(Object.values(SOUND_KINDS))].map(kind => [kind, []]));
    for (const s of texts.filter(s => s.path.startsWith('sounds.'))) {
      const [first, ...rest] = s.path.split('.').slice(1);
      sounds.get(SOUND_KINDS[first] || SONGS).push(namedSetting(id, s, pretty((rest.length ? rest : [first]).join(' ')), s.help.split(SOUND_HELP)[0], true));
    }

    const hardness = numberTable(from, 'hardness', 'How hard blocks are for it',
      'Blocks that are not in this list are as hard as in the game: dirt 0.5, stone 1.5, planks and bricks 2, iron 5. At 0 it walks right through, below 0 it never gets through. Chests and other blocks with contents never break, whatever stands here.',
      'blocks', [{ key: 'hardness', label: 'Hardness', min: -1, max: 100000, scale: 1, start: 50 }],
      row => ({
        text: !row.known ? 'Not a block of the game' : row.hardness < 0 ? 'It never gets through' : !row.hardness ? 'It walks right through'
          : `As hard as ${tidy(neat(row.hardness / 1.5))} blocks of stone${row.hardness === row.usual ? ', as in the game' : `. In the game: ${tidy(row.usual)}`}`,
        share: row.hardness < 0 ? 1 : Math.min(1, Math.sqrt(row.hardness / 100))
      }),
      (a, b) => (b.hardness < 0) - (a.hardness < 0) || b.hardness - a.hardness || a.name.localeCompare(b.name));

    const capitals = 'Words in capitals get scratchy letters, everything else plain ones. %player% is the name of whoever sees it. An empty one leaves its place blank for a moment.';
    const words = (key, title, about) => textList(from, key, title, about, { blank: '(nothing for a moment)', add: 'New words' });

    return boss({
      'The night': { rows: world ? [namedSetting(id, Object.assign(world, { type: 'choice', options: worlds }), 'World', 'Where the night takes place. Everything it breaks there comes back at the end.')] : [] },
      Players: { panels: [textList(from, 'commands', 'Commands that still work',
        'Players can use nothing else during the night, and more than one word allows only that part of a command. Whatever this mode blocks stays blocked. Staff can use all of them.',
        { sign: '/', add: 'Command, like msg', without: 'The list is empty, so every command works that is not blocked.' })] },
      'The screen': { panels: [
        words('screen', 'The flashing words', capitals),
        words('bar', 'The words on its health bar', 'There is room for about 16 letters. ' + capitals),
        words('teleport', 'The words while it teleports to somebody', 'Short ones look best. ' + capitals),
        groupPanel('Very big words', String(Object.keys(SHOUTS).length), 9, false,
          texts.filter(s => SHOUTS[s.path]).map(s => namedSetting(id, s, SHOUTS[s.path], '%player% is their name. Empty = nothing.')))] },
      'The giant': { panels: [groupPanel('Sounds', String([...sounds.values()].flat().length), 9, false, [
        h('p', { class: 'about', text: 'Each is the name of a sound of the game, like minecraft:block.bell.use, or of a file in plugins/ChaosCraft/sounds: bnscream.ogg there is minecraft:chaoscraft.bnscream. Sounds that come from somewhere can have two numbers behind the name: from how many blocks away they are heard, and how high they are (0.5 to 2, 1 = as it was made). Put commas between several of them. Empty = none.' }),
        [...sounds].map(([kind, rows]) => [h('h4', { class: 'kind', text: kind }), rows])])] },
      'What it breaks': { panels: [hardness] }
    }, 1, true);
  }

  // ---------- Mobs ----------

  const MOB_KINDS = { mythicmobs: 'MythicMobs', vanilla: 'Vanilla', custom: 'Yours' };
  const EFFECTS = {
    PULL: 'Pull in', SWING: 'Swing around', SLAM: 'Slam down', LAUNCH: 'Throw up', ANCHOR: 'Hold in place',
    DAMAGE_ONLY: 'Damage only'
  };
  const GRAB = {
    effect: 'What the chain does to a player it has caught.', reach: 'How close a player has to be to be grabbed.',
    damage: 'What being grabbed takes, less what armor stops. Nobody can dodge it, so keep it low.',
    time: 'How long the chain holds on. 20 ticks = 1 second.'
  };

  /** What a field does, in small letters under it. */
  const helpFor = text => text ? h('small', { class: 'help', text }) : null;

  /** A labelled number that saves itself when changed. `save` resolves to whether it worked. */
  function numberField(label, value, min, max, save, step = 'any', help = '') {
    let kept = value;
    const input = h('input', { type: 'number', min, max, step, value: tidy(value), title: between(min, max) });
    input.addEventListener('change', async () => {
      input.classList.remove('saved', 'failed');
      void input.offsetWidth;
      if (input.value === '') { input.value = tidy(kept); return; }
      const wanted = Number(input.value);
      if (await save(wanted)) { kept = wanted; input.classList.add('saved'); }
      else { input.value = tidy(kept); input.classList.add('failed'); }
    });
    const node = h('div', { class: 'field' }, h('label', { text: label }), input, helpFor(help));
    return { node, set: v => { kept = v; if (document.activeElement !== input) input.value = tidy(v); } };
  }

  function options(select, list, chosen) {
    select.replaceChildren(...list.map(([value, text]) => h('option', { value, selected: value === chosen }, text)));
    return select;
  }

  async function mobs() {
    const id = at.mode;
    let data = await api('mobs?mode=' + id);
    if (!data.supported) return h('div', { class: 'panel empty', text: 'This mode does not spawn mobs.' });

    const root = h('div', { class: 'mob-page' });
    const open = new Set();
    let views = [];
    let catalog = null;
    const loadCatalog = async () => (catalog = catalog || await api('mob-catalog'));
    const reload = async () => { data = await api('mobs?mode=' + id); draw(false); };

    /** Sends a change to the list; the answer is the list as it now is. */
    async function send(path, body, rebuild) {
      try {
        data = await api(path, Object.assign({ mode: id }, body));
        if (rebuild) draw(false);
        else views.forEach(view => view());
        return true;
      } catch (error) {
        fail(error);
        return false;
      }
    }

    const shareOf = entry => {
      const total = data.entries.filter(e => e.values.enabled && e.found).reduce((n, e) => n + e.values.weight, 0);
      return entry.values.enabled && entry.found && total ? Math.round(entry.values.weight / total * 100) : 0;
    };

    function spawningCard() {
      const s = data.spawning;
      const set = (key, value) => send('mob-spawning', { key, value }, false);
      const where = options(h('select', { 'aria-label': 'Where they appear' }), [
        ['surface', 'On the ground'], ['player', 'At the player\'s height'], ['random', 'Around the player\'s height (for flyers)']
      ], s['spawn-y-mode']);
      where.addEventListener('change', async () => {
        if (await set('spawn-y-mode', where.value)) where.classList.add('saved');
      });
      const toggle = (title, help, key) => h('div', { class: 'setting' },
        h('div', null, h('strong', { text: title }), h('p', { class: 'all', text: help })),
        h('div', { class: 'control' }, switchFor(s[key], async box => {
          if (!await set(key, box.checked)) box.checked = !box.checked;
        }, title)));
      return h('div', { class: 'panel spawning' },
        toggle('Spawn mobs in this mode', 'Off means this mode sends no mobs at all.', 'enabled'),
        h('div', { class: 'fields' },
          numberField('A spawn every (seconds)', s['spawn-interval-ticks'] / 20, 1, 3600,
            v => set('spawn-interval-ticks', Math.round(v * 20)), 'any', 'How often new ones come. Less = more mobs.').node,
          numberField('Most alive at once', s['max-total-mobs'], 0, 300, v => set('max-total-mobs', v), 1,
            'With this many alive, no new ones come until some die.').node,
          numberField('Most near one player', s['max-mobs-per-player'], 0, 100, v => set('max-mobs-per-player', v), 1,
            'A player with this many within 30 blocks is sent no more.').node,
          numberField('How far from the player (blocks)', s['spawn-distance'], 4, 100, v => set('spawn-distance', v), 'any',
            'How far away they appear. Closer = less time to get ready.').node,
          h('div', { class: 'field' }, h('label', { text: 'Where they appear' }), where,
            helpFor('On the ground suits most mobs. In a cave or a building, use the player\'s height.'))),
        toggle('Remove them when the mode ends', 'Off leaves the survivors in the world.', 'cleanup-on-end'));
    }

    function chainFields(entry, change) {
      const chain = entry.chain;
      const box = switchFor(chain.enabled, async b => {
        if (!await change('chain.enabled', b.checked)) b.checked = !b.checked;
      }, 'Chain grab');
      const effect = options(h('select', { 'aria-label': 'What the chain does' }), Object.entries(EFFECTS), chain.effect);
      effect.addEventListener('change', async () => {
        if (await change('chain.effect', effect.value)) effect.classList.add('saved');
      });
      const reach = numberField('Reach (blocks)', chain['reach-radius'], 4, 30, v => change('chain.reach-radius', v), 'any', GRAB.reach);
      const amount = numberField('Damage (half hearts)', chain.damage, 0, null, v => change('chain.damage', v), 'any', GRAB.damage);
      const percent = numberField('Damage (% of health)', chain['damage-percent'], 0, null, v => change('chain.damage-percent', v),
        'any', 'What being grabbed takes, in % of the player\'s max health. Nobody can dodge it, so keep it low.');
      const time = numberField('How long it holds (ticks)', chain['effect-duration-ticks'], 10, 100,
        v => change('chain.effect-duration-ticks', v), 1, GRAB.time);

      let mode = chain['damage-mode'];
      const buttons = [['amount', 'Set amount'], ['percent', '% of health']].map(([value, text]) =>
        h('button', { onclick: async () => { if (await change('chain.damage-mode', value)) { mode = value; show(); } } }, text));
      const show = () => {
        buttons[0].classList.toggle('on', mode !== 'percent');
        buttons[1].classList.toggle('on', mode === 'percent');
        amount.node.hidden = mode === 'percent';
        percent.node.hidden = mode !== 'percent';
      };
      show();

      return [
        h('div', { class: 'subhead' }, h('strong', { text: 'Chain grab' }), box),
        h('div', { class: 'fields' },
          h('div', { class: 'field' }, h('label', { text: 'What it does' }), effect, helpFor(GRAB.effect)),
          h('div', { class: 'field' }, h('label', { text: 'Damage is' }), h('div', { class: 'segments' }, buttons),
            helpFor('The same half hearts for everyone, or a share of each player\'s max health.')),
          amount.node, percent.node, reach.node, time.node)
      ];
    }

    /** What a number means in the game, or where it came from. */
    const meaning = (number, value) => {
      if (value == null) return [];
      if (number.key === 'damage') return data.damageScale === 1 ? [] : [data.damageScale
        ? `in game on ${mode().presetName}: ${tidy(Math.round(value * data.damageScale * 10) / 10)}` : `no damage on ${mode().presetName}`];
      // A mob walks its speed squared times 43 blocks a second; a player walks 4.3 and sprints 5.6
      if (number.key === 'speed') {
        const pace = value * value * 43;
        return [`about ${tidy(Math.round(pace * 10) / 10)} blocks/s, ${pace > 5.6 ? 'outruns a sprinting player'
          : pace > 4.3 ? 'faster than walking, slower than sprinting' : 'slower than a walking player'}`];
      }
      return [];
    };

    /**
     * One of a mob's own numbers: what counts now, what it is without this mode, and a way back to that.
     * `save` and `reset` resolve to whether it worked.
     */
    function ownNumber(number, save, reset) {
      const input = h('input', { type: 'number', min: number.min, max: number.max ?? null, step: 'any', title: between(number.min, number.max) });
      const note = h('small', { class: 'ingame' });
      const back = h('button', { class: 'back', type: 'button', onclick: async () => { if (await reset()) flash('saved'); } });
      const flash = look => {
        input.classList.remove('saved', 'failed');
        void input.offsetWidth;
        input.classList.add(look);
      };
      const show = now => {
        number = now;
        const several = now.span;
        if (document.activeElement !== input || now.value != null) input.value = now.value == null ? '' : tidy(now.value);
        input.placeholder = several ? 'Each its own' : now.value == null ? (now.every ? 'Their own' : 'Its own') : '';
        const from = now.mythic ? 'MythicMobs' : 'normally';
        note.textContent = several ? `Now ${tidy(several[0])} to ${tidy(several[1])}`
          : [...meaning(now, now.value), now.set ? null : now.mythic ? 'from MythicMobs' : now.value == null ? null : now.every ? 'their own' : 'its own']
            .filter(Boolean).join(' · ');
        back.hidden = !now.set;
        back.textContent = several || now.every ? 'Back to their own'
          : now.own == null ? 'Back to its own' : `Back to ${tidy(now.own)} (${from})`;
      };
      input.addEventListener('change', async () => {
        if (input.value === '') { show(number); return; }
        if (await save(Number(input.value))) flash('saved');
        else { show(number); flash('failed'); }
      });
      const node = h('div', { class: 'field' }, h('label', { text: number.label }), input, note, back, helpFor(number.help));
      show(number);
      return { node, set: show };
    }

    /** The same number of every mob in the list as if they were one mob. */
    function allNumbers() {
      const entries = data.entries;
      return entries[0].numbers.map((first, n) => {
        const each = entries.map(e => e.numbers[n]);
        const known = each.map(e => e.value).filter(v => v != null);
        const same = known.length === each.length && known.every(v => v === known[0]);
        return Object.assign({}, first, {
          every: true, mythic: false, own: null, set: each.some(e => e.set), value: same ? known[0] : null,
          span: same || !known.length ? null : [Math.min(...known), Math.max(...known)]
        });
      });
    }

    function allMobs() {
      const all = (field, value) => send('mob-change-all', { field, value }, false);
      const boxes = allNumbers().map(n => ownNumber(n, v => all(n.key, v), () => all('own', n.key)));
      views.push(() => allNumbers().forEach((n, i) => boxes[i].set(n)));
      return h('div', { class: 'panel simple-all' },
        h('header', null, h('h3', { text: 'All mobs in this mode' })),
        h('p', { text: `What you set here is written to all ${data.entries.length} of them, and counts instead of what MythicMobs or Minecraft gives them. Tune on a card changes just that one.` }),
        h('div', { class: 'fields' }, boxes.map(b => b.node)));
    }

    function mobCard(entry, i) {
      const key = entry.type + ':' + entry.id;
      let node;
      const change = (field, value) => send('mob-change', { index: i, id: entry.id, field, value }, false);
      const share = h('span', { class: 'chip' });
      const summary = h('p');
      const boxes = {};
      const numbers = {};
      const field = (name, label, min, max, step, help) => {
        boxes[name] = numberField(label, entry.values[name], min, max, v => change(name, v), step, help);
        return boxes[name].node;
      };
      const update = now => {
        entry = now;
        for (const [name, box] of Object.entries(boxes)) box.set(now.values[name]);
        for (const number of now.numbers) numbers[number.key]?.set(number);
        const v = now.values;
        share.textContent = v.enabled ? `${shareOf(now)}% of spawns` : 'Off';
        const has = Object.fromEntries(now.numbers.map(n => [n.key, n.value]));
        summary.textContent = [
          has.health == null ? 'its own health' : `${tidy(has.health)} health`,
          has.damage == null ? null : `hits for ${tidy(has.damage)}`,
          has.speed == null ? null : `speed ${tidy(has.speed)}`,
          has['follow-range'] == null ? null : `tracks ${tidy(has['follow-range'])} blocks`,
          v['max-alive'] > 0 ? `${v['max-alive']} alive at most` : null,
          v['cooldown-seconds'] > 0 ? `${v['cooldown-seconds']} s between` : null,
          v['start-after-seconds'] > 0 ? `from ${v['start-after-seconds']} s` : null
        ].filter(Boolean).join(' · ');
        node.classList.toggle('disabled', !v.enabled);
      };

      const player = options(h('select', { 'aria-label': 'Player' }), data.players.map(p => [p, p]),
        data.players.includes(info.who) ? info.who : data.players[0]);
      const spawnOne = h('button', { class: 'btn small', disabled: !data.players.length || !entry.found, onclick: async () => {
        try {
          await api('mob-try', { mode: id, id: entry.id, type: entry.type, player: player.value });
          toast(`${entry.name} is next to ${player.value}`);
        } catch (error) { fail(error); }
      } }, data.players.length ? 'Spawn one' : 'Nobody is online');

      let sure = false;
      const remove = h('button', { class: 'btn small ghost', onclick: async () => {
        // A second press, so one stray click never drops a mob
        if (!sure) {
          sure = true;
          remove.textContent = 'Really remove?';
          remove.classList.add('danger');
          setTimeout(() => { sure = false; remove.textContent = 'Remove'; remove.classList.remove('danger'); }, 3000);
          return;
        }
        if (await send('mob-remove', { index: i, id: entry.id }, true)) toast(`Removed ${entry.name}`);
      } }, 'Remove');

      const fields = h('div');
      const build = () => {
        if (fields.childElementCount) return;
        for (const n of entry.numbers) numbers[n.key] = ownNumber(n, v => change(n.key, v), () => change('own', n.key));
        fields.append(
          h('div', { class: 'fields' }, Object.values(numbers).map(n => n.node),
            h('h4', { class: 'wide', text: 'Spawning' }),
            field('weight', 'How often it is picked', 1, 1000, 1, 'Compared with the other mobs here: 20 comes twice as often as 10.'),
            field('max-alive', 'Most alive (0 = no limit)', 0, 200, 1, 'With this many of it alive, it does not come until some die.'),
            field('cooldown-seconds', 'Wait between spawns (s)', 0, 3600, 1, 'Once it has come, it stays away for this long. 0 = no wait.'),
            field('start-after-seconds', 'Not before (s into the mode)', 0, 3600, 1, 'Keeps a hard mob for later in the round. 0 = from the start.'),
            field('min-count', 'Fewest per spawn', 1, 20, 1, 'At least this many of it come at the same time.'),
            field('max-count', 'Most per spawn', 1, 20, 1, 'At most this many of it come at the same time.')),
          ...(entry.chain ? chainFields(entry, change) : []));
      };
      const tune = h('button', { class: 'btn small primary', onclick: () => {
        build();
        if (node.classList.toggle('open')) open.add(key);
        else open.delete(key);
      } }, 'Tune');

      node = h('div', { class: 'panel mob', style: `--i:${i}` },
        h('header', null,
          h('h3', { text: entry.name, title: entry.id }),
          h('span', { class: 'move', style: `--c:${entry.type === 'custom' ? '#6ad48a' : entry.type === 'vanilla' ? '#4d8dff' : '#ff9430'}`,
            text: MOB_KINDS[entry.type] }),
          switchFor(entry.values.enabled, async box => {
            if (!await change('enabled', box.checked)) box.checked = !box.checked;
          }, `Spawn ${entry.name}`)),
        entry.found ? null : h('p', { class: 'problem', text: 'The server has no mob by this name any more.' }),
        summary,
        h('footer', null, share, tune, spawnOne, player, remove),
        h('div', { class: 'drawer' }, h('div', null, fields)));
      player.hidden = data.players.length < 2;
      update(entry);
      if (open.has(key)) { build(); node.classList.add('open'); }
      views.push(() => data.entries[i] && update(data.entries[i]));
      return node;
    }

    function ownCard(mob) {
      const used = data.entries.some(e => e.type === 'custom' && e.id === mob.id);
      const abilities = mob.abilities || [];
      return h('div', { class: 'panel mob' },
        h('header', null, h('h3', { text: mob.name.replace(/&[0-9a-fk-or]/gi, '') }),
          h('span', { class: 'move', style: '--c:#6ad48a', text: pretty(mob.creature.toLowerCase()) })),
        h('p', { text: `${tidy(mob.health)} health · hits for ${tidy(mob.damage)}${mob.model ? ' · model ' + mob.model : ''}` }),
        h('div', { class: 'moves' }, abilities.map(a => h('span', { class: 'move', style: '--c:#b06bff', text: pretty(a) }))),
        h('footer', null,
          h('button', { class: 'btn small primary', disabled: used, onclick: async () => {
            if (await send('mob-add', { id: mob.id, type: 'custom' }, true)) toast('Added to this mode');
          } }, used ? 'In this mode' : 'Add to this mode'),
          h('button', { class: 'btn small', onclick: () => editor(mob) }, 'Edit'),
          h('button', { class: 'btn small ghost', onclick: () => removeOwn(mob) }, 'Delete')));
    }

    function removeOwn(mob) {
      openModal(h('div', null,
        h('h2', { text: `Delete ${mob.name.replace(/&[0-9a-fk-or]/gi, '')}?` }),
        h('p', { style: 'color:var(--muted);margin:10px 0 18px', text: 'It is taken out of every mode that uses it.' }),
        h('div', { style: 'display:flex;gap:10px;justify-content:flex-end' },
          h('button', { class: 'btn', onclick: () => closeModal() }, 'Keep it'),
          h('button', { class: 'btn primary', onclick: async () => {
            closeModal();
            try {
              await api('mob-delete', { id: mob.id });
              catalog = null;
              await reload();
              toast('Mob deleted');
            } catch (error) { fail(error); }
          } }, 'Delete'))), { narrow: true });
    }

    async function picker() {
      let list;
      try { list = await loadCatalog(); } catch (error) { fail(error); return; }
      const sources = {
        mythicmobs: list.mythic.map(m => ({ id: m.id, name: m.name || m.id,
          note: [m.id, m.creature.toLowerCase(), m.health ? tidy(m.health) + ' health' : ''].filter(Boolean).join(' · ') })),
        vanilla: list.vanilla.map(v => ({ id: v, name: pretty(v.toLowerCase()), note: v })),
        custom: data.custom.map(m => ({ id: m.id, name: m.name.replace(/&[0-9a-fk-or]/gi, ''), note: m.creature.toLowerCase() }))
      };
      let kind = sources.mythicmobs.length ? 'mythicmobs' : 'vanilla';
      const found = h('div', { class: 'pick-list' });
      const search = h('input', { type: 'search', placeholder: 'Search by name', 'aria-label': 'Search mobs' });

      const show = () => {
        const term = search.value.trim().toLowerCase();
        const matches = sources[kind].filter(m => !term || (m.name + ' ' + m.note).toLowerCase().includes(term));
        found.replaceChildren(...matches.slice(0, 80).map(m => {
          const used = data.entries.some(e => e.type === kind && e.id === m.id);
          const add = h('button', { class: 'btn small', disabled: used, onclick: async () => {
            if (await send('mob-add', { id: m.id, type: kind }, true)) {
              add.textContent = 'Added';
              add.disabled = true;
              toast(`Added ${m.name}`);
            }
          } }, used ? 'Added' : 'Add');
          return h('div', { class: 'pick' }, h('div', null, h('strong', { text: m.name }), h('small', { text: m.note })), add);
        }));
        if (matches.length > 80) found.append(h('p', { class: 'locked', text: `${matches.length - 80} more. Search to narrow it down.` }));
        if (!matches.length) found.append(h('p', { class: 'locked', text: kind === 'custom' ? 'You have not made any yet.' : 'Nothing matches that.' }));
      };
      const tabs = h('div', { class: 'segments' }, Object.keys(sources).map(name =>
        h('button', { class: name === kind ? 'on' : null, onclick: e => {
          kind = name;
          for (const b of tabs.children) b.classList.toggle('on', b === e.currentTarget);
          show();
        } }, `${MOB_KINDS[name]} (${sources[name].length})`)));
      search.addEventListener('input', show);
      show();
      openModal(h('div', { class: 'sheet' }, h('h2', { text: 'Add a mob' }), tabs, search, found), { medium: true });
      search.focus();
    }

    async function editor(mob) {
      let list;
      try { list = await loadCatalog(); } catch (error) { fail(error); return; }
      const now = mob || {
        name: '', creature: 'ZOMBIE', health: 200, damage: 12, speed: 1, size: 1, 'knockback-resistance': 0,
        glowing: false, equipment: {}, model: '', abilities: [], 'ability-damage': 24,
        'chain-attack': { enabled: true, effect: 'PULL', 'reach-radius': 12, damage: 15, 'effect-duration-ticks': 30 }
      };
      const chain = now['chain-attack'];
      const named = v => [v, pretty(v.toLowerCase())];
      const box = (label, input, help) => h('div', { class: 'field' }, h('label', { text: label }), input, helpFor(help));
      const num = (value, min, max) => h('input', { type: 'number', value: tidy(value), min, max, step: 'any' });
      const check = (value, label) => {
        const input = h('input', { type: 'checkbox', checked: value, 'aria-label': label });
        return { input, node: h('label', { class: 'switch' }, input, h('i')) };
      };

      const name = h('input', { type: 'text', value: now.name, maxlength: 48, placeholder: '&cIron Jailer' });
      const creature = options(h('select'), list.creatures.map(named), now.creature);
      const health = num(now.health, 1, 100000);
      const damage = num(now.damage, 0, null);
      const speed = num(now.speed, 0.2, 3);
      const size = num(now.size, 0.3, 4);
      const knockback = num(now['knockback-resistance'], 0, 1);
      const glowing = check(now.glowing, 'Glowing');
      const models = [...new Set(['', ...list.models, now.model])];
      const model = options(h('select'), models.map(m => [m, m || 'None: the creature\'s own look']), now.model);
      const gear = {};
      const slots = { hand: 'Main hand', 'off-hand': 'Off hand', head: 'Head', chest: 'Chest', legs: 'Legs', feet: 'Feet' };
      for (const slot of Object.keys(slots)) {
        const worn = now.equipment[slot] || '';
        const items = [...new Set(['', ...list.items[slot], worn])];
        gear[slot] = options(h('select'), items.map(v => [v, v ? pretty(v.toLowerCase()) : 'Nothing']), worn);
      }
      const picked = list.abilities.map(a => {
        const input = h('input', { type: 'checkbox', checked: now.abilities.includes(a.id) });
        return { id: a.id, input, node: h('label', { class: 'ability' }, input,
          h('span', null, h('strong', { text: a.label }), h('small', { text: a.help }))) };
      });
      const abilityDamage = num(now['ability-damage'], 0, null);
      const grab = check(chain.enabled, 'Chain grab');
      const effect = options(h('select'), Object.entries(EFFECTS), chain.effect);
      const reach = num(chain['reach-radius'], 4, 30);
      const grabDamage = num(chain.damage, 0, null);
      const grabTime = num(chain['effect-duration-ticks'], 10, 100);

      const value = () => ({
        name: name.value, creature: creature.value, health: Number(health.value), damage: Number(damage.value),
        speed: Number(speed.value), size: Number(size.value), 'knockback-resistance': Number(knockback.value),
        glowing: glowing.input.checked, model: model.value,
        equipment: Object.fromEntries(Object.entries(gear).filter(([, s]) => s.value).map(([slot, s]) => [slot, s.value])),
        abilities: picked.filter(a => a.input.checked).map(a => a.id), 'ability-damage': Number(abilityDamage.value),
        'chain-attack': {
          enabled: grab.input.checked, effect: effect.value, 'reach-radius': Number(reach.value),
          damage: Number(grabDamage.value), 'effect-duration-ticks': Math.round(Number(grabTime.value))
        }
      });

      const save = async add => {
        if (!name.value.trim()) { name.classList.add('failed'); name.focus(); return; }
        try {
          const saved = await api('mob-save', { id: mob ? mob.id : '', mob: value() });
          catalog = null;
          closeModal();
          if (add) await send('mob-add', { id: saved.id, type: 'custom' }, true);
          else await reload();
          toast(mob ? 'Saved. Mobs already out keep their old numbers.' : 'Your mob is ready');
        } catch (error) { fail(error); }
      };

      openModal(h('form', { class: 'sheet', onsubmit: e => { e.preventDefault(); save(false); } },
        h('h2', { text: mob ? 'Change your mob' : 'Make a new mob' }),
        h('div', { class: 'fields' },
          box('Name (colour codes like &c work)', name, 'Players see it over its head.'),
          box('Creature', creature, 'The Minecraft mob it is made of. It moves and fights like that one.'),
          box('Health', health, 'In half hearts. A player and a zombie have 20.'),
          box('Melee damage (half hearts)', damage, 'What a punch or a bite takes, less what armor stops.'),
          box('Speed ×', speed, 'Times the speed of that creature: 1 = as fast, 2 = twice as fast.'),
          box('Size ×', size, 'Times its size: 1 = as big, 2 = twice as big. A model keeps its own size.'),
          box('Knockback resistance (0 to 1)', knockback, '0 = hits push it back as usual, 1 = never.'),
          box('Glowing outline', glowing.node, 'Players see its outline, also through walls.'),
          box('ModelEngine model', model, 'What it looks like in place of the creature.')),
        h('div', { class: 'subhead' }, h('strong', { text: 'Gear' }), h('span', { class: 'locked', text: 'What it holds and wears. It never drops any of it' })),
        h('div', { class: 'fields' }, Object.entries(slots).map(([slot, label]) => box(label, gear[slot]))),
        h('div', { class: 'subhead' }, h('strong', { text: 'Abilities' })),
        h('div', { class: 'abilities' }, picked.map(a => a.node)),
        h('div', { class: 'fields' }, box('Ability damage (half hearts)', abilityDamage, 'What an ability that hits takes, less what armor stops.')),
        h('div', { class: 'subhead' }, h('strong', { text: 'Chain grab (Chain mode)' }), grab.node),
        h('div', { class: 'fields' }, box('What it does', effect, GRAB.effect), box('Reach (blocks)', reach, GRAB.reach),
          box('Damage (half hearts)', grabDamage, GRAB.damage), box('How long it holds (ticks)', grabTime, GRAB.time)),
        h('div', { class: 'actions' },
          mob ? null : h('button', { class: 'btn', type: 'button', onclick: () => save(true) }, 'Save and add to this mode'),
          h('button', { class: 'btn primary', type: 'submit' }, 'Save mob'))), { medium: true });
      name.focus();
    }

    function draw(animate) {
      views = [];
      const stagger = animate ? ' stagger' : '';
      const scale = data.damageScale;
      const note = scale === 1 ? null : h('div', { class: 'panel hint', text: scale
        ? `On ${mode().presetName}, these mobs hit ×${tidy(Math.round(scale * 100) / 100)} as hard as set below.`
        : `On ${mode().presetName}, mobs do no damage.` });
      root.replaceChildren(
        ...(note ? [note] : []),
        spawningCard(),
        ...(data.note ? [h('div', { class: 'panel hint', text: data.note })] : []),
        ...(data.entries.length > 1 ? [allMobs()] : []),
        h('div', { class: 'section-title' }, h('h2', { text: 'Mobs in this mode' }),
          h('p', { text: data.active ? `${data.alive} alive right now. Changes apply right away.` : 'Changes apply the next time this mode runs.' }),
          h('div', { class: 'right' }, h('button', { class: 'btn small primary', onclick: picker }, 'Add a mob'))),
        data.entries.length ? h('div', { class: 'mobs' + stagger }, data.entries.map(mobCard))
          : h('div', { class: 'panel empty', text: 'No mobs yet. Add one.' }),
        h('div', { class: 'section-title' }, h('h2', { text: 'Your own mobs' }),
          h('p', { text: 'Shared by every mode.' }),
          h('div', { class: 'right' }, h('button', { class: 'btn small', onclick: () => editor(null) }, 'Make a new mob'))),
        data.custom.length ? h('div', { class: 'mobs' + stagger }, data.custom.map(ownCard))
          : h('div', { class: 'panel empty', text: 'Pick a creature, give it health, gear, a model and abilities.' }));
    }

    draw(true);
    return root;
  }

  // ---------- Settings ----------

  /**
   * The input for one setting of a mode. With live, numbers that have a range get a slider, and live is
   * told every value while it is still being chosen, and the real one once it is saved or refused.
   */
  function settingControl(id, setting, live) {
    if (!setting.editable) {
      return h('div', { class: 'control', style: 'flex-direction:column;align-items:stretch;width:100%' },
        h('pre', { text: String(setting.value) }),
        h('span', { class: 'locked', text: 'Change this one in the file' }));
    }
    const save = async (input, value) => {
      input.classList.remove('saved', 'failed');
      void input.offsetWidth;
      try {
        await api('setting', { mode: id, path: setting.path, value });
        setting.value = value;
        input.classList.add('saved');
        toast(`Saved ${pretty(setting.path.split('.').pop())}`);
      } catch (error) {
        if (input.type === 'checkbox') input.checked = setting.value;
        else input.value = setting.value;
        input.classList.add('failed');
        fail(error);
      }
      live?.(setting.value);
    };
    if (setting.type === 'boolean') {
      return h('div', { class: 'control' }, switchFor(setting.value, box => save(box, box.checked), setting.path));
    }
    if (setting.type === 'color') {
      const picker = h('input', { type: 'color', value: setting.value, 'aria-label': setting.path });
      picker.addEventListener('input', () => live?.(picker.value));
      picker.addEventListener('change', () => save(picker, picker.value));
      return h('div', { class: 'control' }, picker);
    }
    if (setting.type === 'choice') {
      const select = options(h('select', { 'aria-label': setting.path }), setting.options.map(o => Array.isArray(o) ? o : [o, pretty(o)]), setting.value);
      select.addEventListener('change', () => save(select, select.value));
      return h('div', { class: 'control' }, select);
    }
    const numeric = setting.type !== 'text';
    const input = h('input', {
      type: numeric ? 'number' : 'text', step: setting.type === 'whole' ? 1 : 'any', value: setting.value,
      maxlength: numeric ? null : 200, 'aria-label': setting.path,
      min: setting.min ?? null, max: setting.max ?? null
    });
    let slider = null;
    if (live && setting.max !== undefined) {
      const step = setting.type === 'whole' || setting.max - setting.min > 50 ? 1 : 0.1;
      slider = h('input', { type: 'range', min: setting.min, max: setting.max, step, value: setting.value, 'aria-label': setting.path });
      const fill = () => slider.style.setProperty('--fill', (slider.value - setting.min) / (setting.max - setting.min) * 100 + '%');
      fill();
      slider.addEventListener('input', () => { fill(); input.value = slider.value; live(Number(slider.value)); });
      slider.addEventListener('change', () => save(input, Number(slider.value)).then(follow));
      function follow() { slider.value = setting.value; fill(); }
      input.addEventListener('saved', follow);
    }
    input.addEventListener('change', async () => {
      if (numeric && input.value === '') { input.value = setting.value; return; }
      await save(input, numeric ? Number(input.value) : input.value);
      if (slider) input.dispatchEvent(new Event('saved'));
    });
    return h('div', { class: 'control' + (slider ? ' sliding' : '') }, slider, input);
  }

  // ---------- Look ----------

  const LOOKS = [
    ['light-color', 'Light color'], ['world-tint', 'World tint'], ['fog', 'Fog'],
    ['fog-color', 'Fog color'], ['sunset-glow', 'Sunset glow'], ['stars', 'Stars'], ['sky-light', 'Sun and moon light']
  ];

  async function look() {
    const id = at.mode;
    const data = await api('settings?mode=' + id);
    // What the picture shows: the saved values, or the one being chosen right now
    const now = Object.fromEntries(data.settings.map(s => [s.path, s.value]));
    const picture = skyPicture(now, mode().color);

    const cards = LOOKS.map(([group, title], i) => {
      const mine = data.settings.filter(s => s.path.startsWith(group + '.'));
      const power = mine.find(s => s.path === group + '.enabled');
      if (!power) return null;
      const rows = mine.filter(s => s !== power).map(setting => ({ setting, node: h('div', { class: 'look-row' },
        h('label', null, h('strong', { text: pretty(setting.path.slice(group.length + 1)) }), h('small', { text: setting.help })),
        settingControl(id, setting, value => show(setting.path, value))) }));
      const card = h('div', { class: 'panel look-card', style: `--i:${i}` },
        h('header', null, h('h3', { text: title }), settingControl(id, power, value => show(power.path, value))),
        h('p', { text: power.help }),
        h('div', { class: 'look-rows' }, rows.map(row => row.node)));
      const refresh = () => {
        card.classList.toggle('off', !now[power.path]);
        // Only fog that moves has a closest point
        for (const { setting, node } of rows) node.hidden = setting.path === 'fog.closest' && now['fog.movement'] === 'steady';
      };
      function show(path, value) {
        now[path] = value;
        refresh();
        picture.changed();
      }
      refresh();
      return card;
    });

    const page = h('div', null,
      h('figure', { class: 'panel sky-picture' }, picture.canvas,
        h('figcaption', null, picture.words, h('span', { text: 'A rough picture to choose by, not the real game. The hills stand 30, 70 and 160 blocks away.' }))),
      h('div', { class: 'looks stagger' }, cards));
    page.mounted = picture.start;
    return page;
  }

  /** Paints a small night scene with the light, fog and sky in look, a map of setting paths to values. */
  function skyPicture(look, accent) {
    const canvas = h('canvas', { role: 'img', 'aria-label': 'What this mode looks like with these settings' });
    const words = h('b');
    const pen = canvas.getContext('2d');
    const still = matchMedia('(prefers-reduced-motion: reduce)').matches;
    const rgb = hex => [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16));
    const mix = (a, b, share) => a.map((v, i) => v + (b[i] - v) * share);
    const times = (a, b) => a.map((v, i) => v * b[i] / 255);
    const css = (c, alpha = 1) => `rgba(${c.map(Math.round).join(',')},${alpha})`;
    const clamp = v => Math.max(0, Math.min(1, v));
    const color = group => look[group + '.enabled'] ? rgb(look[group + '.color']) : null;
    // The same scene every time
    let seed = 7;
    const random = () => (seed = seed * 16807 % 2147483647) / 2147483647;
    const stars = Array.from({ length: 170 }, () => [random(), random() * 0.8, 0.6 + random() * 1.3, random() * 7]);
    const clouds = Array.from({ length: 5 }, (_, i) => [i / 5 + random() * 0.1, 0.12 + random() * 0.2, 0.08 + random() * 0.09]);
    const hills = [[160, 0.60, 0.15, 46], [70, 0.72, 0.12, 34], [30, 0.86, 0.06, 26]].map(([blocks, base, height, steps]) => ({
      blocks, tops: Array.from({ length: steps }, (_, i) =>
        base - height * (0.5 + 0.5 * Math.sin(i * 0.42 + blocks) * Math.cos(i * 0.17 + blocks * 2)) + random() * 0.012)
    }));
    const lamps = [0.16, 0.47, 0.8];

    /** How many blocks away the fog is at this moment, or null without any. Seconds. */
    function fogNow(time) {
      if (!look['fog.enabled']) return null;
      const far = look['fog.distance'];
      const near = look['fog.closest'];
      // A whole round of closing in takes ten seconds here
      const way = look['fog.movement'] === 'breathing' ? 0.5 - 0.5 * Math.cos(time * Math.PI / 8)
        : look['fog.movement'] === 'closing' ? clamp((time % 13) / 10) : 0;
      return far + (near - far) * way;
    }

    function paint(time) {
      const width = canvas.width;
      const height = canvas.height;
      const fog = fogNow(time);
      const share = blocks => fog === null ? blocks / 1024 : clamp((blocks - fog / 4) / (fog * 0.75));
      const tint = color('world-tint') || [122, 122, 255];
      const glow = color('sunset-glow');
      const low = mix([30, 42, 86], rgb(accent), 0.3);
      const mist = color('fog-color') || mix(low, [150, 160, 185], 0.25);
      const sky = fog === null ? 0.15 : clamp(1.15 - fog / 420);

      let paintSky = pen.createLinearGradient(0, 0, 0, height * 0.75);
      paintSky.addColorStop(0, css(mix([8, 11, 34], mist, sky * 0.75)));
      paintSky.addColorStop(1, css(mix(low, mist, sky)));
      pen.fillStyle = paintSky;
      pen.fillRect(0, 0, width, height);

      const bright = look['stars.enabled'] ? look['stars.brightness'] / 100 : 0.5;
      pen.fillStyle = '#fff';
      for (const [x, y, size, phase] of stars) {
        pen.globalAlpha = clamp(bright * (1 - y * 0.6) * (0.85 + 0.15 * Math.sin(time * 2 + phase)));
        pen.fillRect(x * width, y * height * 0.8, size * height / 260, size * height / 260);
      }
      pen.globalAlpha = 1;

      if (glow) {
        pen.save();
        pen.translate(width * 0.8, height * 0.66);
        pen.scale(1, 0.55);
        const sun = pen.createRadialGradient(0, 0, 0, 0, 0, width * 0.42);
        sun.addColorStop(0, css(glow, 0.95));
        sun.addColorStop(0.45, css(glow, 0.4));
        sun.addColorStop(1, css(glow, 0));
        pen.fillStyle = sun;
        pen.fillRect(-width, -height * 1.4, width * 2, height * 2.8);
        pen.restore();
      }

      pen.fillStyle = css(times([205, 210, 225], tint), 0.42 * (1 - share(230)));
      for (const [x, y, size] of clouds) {
        const left = ((x + time * 0.004) % 1.2 - 0.1) * width;
        pen.fillRect(left, y * height, size * width, height * 0.028);
        pen.fillRect(left + size * width * 0.2, y * height - height * 0.022, size * width * 0.5, height * 0.03);
      }

      // How the game turns a light level into brightness, next to a usual night
      const level = look['sky-light.enabled'] ? look['sky-light.level'] / 15 : null;
      const moon = level === null ? 1 : Math.min(2, level / (4 - 3 * level) / 0.24);
      for (const { blocks, tops } of hills) {
        const ground = times([92, 112, 104].map(v => v * (0.45 + 6 / blocks) * moon + 3), mix(tint, [255, 255, 255], 0.15));
        const lost = share(blocks);
        const across = pen.createLinearGradient(0, 0, width, 0);
        across.addColorStop(0, css(mix(ground, mist, lost)));
        across.addColorStop(0.45, css(mix(ground, mist, lost)));
        across.addColorStop(0.85, css(mix(ground, glow ? mix(mist, glow, 0.6) : mist, lost)));
        pen.fillStyle = across;
        const step = width / tops.length;
        tops.forEach((top, i) => pen.fillRect(Math.floor(i * step), top * height, Math.ceil(step) + 1, height));
      }

      const light = color('light-color') || [255, 216, 140];
      for (const x of lamps) {
        const near = hills[2].tops;
        const foot = near[Math.floor(x * near.length)] * height;
        const flame = foot - height * 0.115;
        const reach = height * 0.36;
        pen.globalCompositeOperation = 'lighter';
        const shine = pen.createRadialGradient(x * width, flame, 0, x * width, flame, reach);
        const flicker = 0.62 + 0.04 * Math.sin(time * 7 + x * 20);
        shine.addColorStop(0, css(light, flicker));
        shine.addColorStop(0.35, css(light, flicker * 0.36));
        shine.addColorStop(1, css(light, 0));
        pen.fillStyle = shine;
        pen.fillRect(x * width - reach, flame - reach, reach * 2, reach * 2);
        pen.globalCompositeOperation = 'source-over';
        const block = height * 0.032;
        pen.fillStyle = '#2a2018';
        pen.fillRect(x * width - block * 0.2, flame, block * 0.4, foot - flame);
        pen.fillStyle = css(mix(light, [255, 255, 255], 0.72));
        pen.fillRect(x * width - block / 2, flame - block / 2, block, block);
      }
      words.textContent = fog === null ? 'No fog' : `Fog ${Math.round(fog)} blocks away`;
    }

    function fit() {
      const scale = Math.min(2, devicePixelRatio || 1);
      const width = Math.round(canvas.clientWidth * scale);
      const height = Math.round(canvas.clientHeight * scale);
      if (canvas.width !== width || canvas.height !== height) Object.assign(canvas, { width, height });
      return width > 0 && height > 0;
    }

    let last = 0;
    function frame(ms) {
      if (!canvas.isConnected) return;
      // 30 pictures a second is plenty
      if (ms - last > 30 && fit()) {
        last = ms;
        paint(ms / 1000);
      }
      requestAnimationFrame(frame);
    }
    // Without motion, moving fog is shown halfway
    const once = () => { if (fit()) paint(look['fog.movement'] === 'closing' ? 5 : 4); };
    return {
      canvas, words,
      start: () => still ? once() : requestAnimationFrame(frame),
      changed: () => { if (still) once(); }
    };
  }

  // ---------- All settings ----------

  async function settings() {
    const id = at.mode;
    let data = await api('settings?mode=' + id);
    const groups = h('div', { class: 'stagger' });
    let term = '';
    const open = new Set();
    // These have a tab of their own; a search still finds them
    const elsewhere = new Set([...LOOKS.map(([group]) => group), 'damage-for-all']);
    const own = { sun: path => SUN_WORDS[path], blood: isBloodText }[mode().own] || (() => false);
    const where = { sun: ', and what the sun does on the Sun tab', blood: ', and everything about the night on the Blood Night tab',
      oblivion: ', and its times, its screen and the purple ground on the Oblivion tab' }[mode().own] || '';

    function list() {
      const byGroup = new Map();
      for (const setting of data.settings) {
        if (term && !(setting.path + ' ' + setting.help).toLowerCase().includes(term)) continue;
        const dot = setting.path.indexOf('.');
        const group = dot < 0 ? 'general' : setting.path.slice(0, dot);
        if (!term && (elsewhere.has(group) || own(setting.path))) continue;
        if (!byGroup.has(group)) byGroup.set(group, []);
        byGroup.get(group).push(setting);
      }
      const names = [...byGroup.keys()].sort((a, b) => (b === 'general') - (a === 'general'));
      groups.replaceChildren(...names.map((name, i) => {
        const inside = h('div');
        const fill = () => {
          if (inside.childElementCount) return;
          inside.append(...byGroup.get(name).map(s => {
            const dot = s.path.indexOf('.');
            return h('div', { class: 'setting' },
              h('div', null, h('strong', { text: pretty(dot < 0 ? s.path : s.path.slice(dot + 1)) }),
                s.help ? h('p', { text: s.help, title: 'Click to read all of it', onclick: e => e.currentTarget.classList.toggle('all') }) : null),
              settingControl(id, s));
          }));
        };
        const node = h('div', { class: 'panel group', style: `--i:${i}` });
        const header = h('header', { tabindex: '0', role: 'button' },
          icon('chev', 'chev'), h('h3', { text: pretty(name) }), h('small', { text: String(byGroup.get(name).length) }));
        const toggle = () => {
          fill();
          // One frame closed, so that opening animates
          requestAnimationFrame(() => {
            if (node.classList.toggle('open')) open.add(name);
            else open.delete(name);
          });
        };
        header.addEventListener('click', toggle);
        header.addEventListener('keydown', e => {
          if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); toggle(); }
        });
        node.append(header, h('div', { class: 'drawer' }, h('div', null, inside)));
        if (term || open.has(name) || (name === 'general' && !open.size)) {
          fill();
          node.classList.add('open');
        }
        return node;
      }));
      if (!names.length) groups.replaceChildren(h('div', { class: 'panel empty', text: 'Nothing matches that.' }));
    }

    const search = h('input', { type: 'search', placeholder: 'Search settings', 'aria-label': 'Search settings' });
    let wait;
    search.addEventListener('input', () => {
      clearTimeout(wait);
      wait = setTimeout(() => {
        term = search.value.trim().toLowerCase();
        groups.className = '';
        list();
      }, 150);
    });
    list();
    return h('div', null,
      h('div', { class: 'toolbar' }, search, h('span', { class: 'count', text: `Light, fog and sky are on the Look tab${where}. Settings that run commands stay in the files.` })),
      groups);
  }

  // ---------- Resource packs ----------

  const size = bytes => bytes < 0 ? '' : bytes < 1048576 ? `${Math.max(1, Math.round(bytes / 1024))} KB`
    : `${(bytes / 1048576).toFixed(1)} MB`;

  async function packs() {
    let data = await api('packs');
    const page = h('div', { class: 'packs stagger' });

    /** Sends a change; the answer is the new state of everything. */
    async function change(path, body, done) {
      try {
        data = await api(path, body);
        if (done) toast(done);
      } catch (error) {
        fail(error);
      }
      draw();
    }

    function sending() {
      const prompt = h('input', { type: 'text', value: data.prompt, maxlength: 200, 'aria-label': 'Message players see' });
      const save = patch => change('pack-options', Object.assign({
        enabled: data.enabled, required: data.required, resendOnChange: data.resendOnChange, prompt: data.prompt
      }, patch), 'Saved');
      prompt.addEventListener('change', () => save({ prompt: prompt.value }));
      const line = (title, help, key) => h('div', { class: 'setting' },
        h('div', null, h('strong', { text: title }), h('p', { class: 'all', text: help })),
        h('div', { class: 'control' }, switchFor(data[key], box => save({ [key]: box.checked }), title)));

      const address = data.hosting;
      const warning = !address ? 'The web panel has no port, so server files cannot be hosted.'
        : /\/\/(localhost|127\.|0\.0\.0\.0)/.test(address)
          ? 'Players cannot reach this address. Set "address" in web.yml to your server\'s address.' : null;

      return h('div', { class: 'panel', style: '--i:0' },
        line('Send packs when players join', 'Off means ChaosCraft sends nothing.', 'enabled'),
        line('Players must accept', 'Saying no disconnects them.', 'required'),
        line('Send again when a file changes', 'For example after /meg reload. Everyone online gets the new version.', 'resendOnChange'),
        h('div', { class: 'setting' },
          h('div', null, h('strong', { text: 'Message players see' }), h('p', { class: 'all', text: 'Shown when the game asks them to accept.' })),
          h('div', { class: 'control' }, prompt)),
        h('footer', { class: 'pack-foot' },
          warning ? h('span', { class: 'problem', text: warning })
            : h('span', { class: 'locked', text: `Server files are hosted at ${address}` }),
          h('button', { class: 'btn primary small', disabled: !data.enabled, onclick: async () => {
            try {
              const result = await api('pack-send', {});
              toast(`Sent to ${result.players} player${result.players === 1 ? '' : 's'}`);
            } catch (error) { fail(error); }
          } }, 'Send to everyone now')));
    }

    function card(pack, i) {
      let sure = false;
      const remove = h('button', { class: 'btn small ghost', onclick: () => {
        // A second press, so one stray click never drops a pack
        if (!sure) {
          sure = true;
          remove.textContent = 'Really remove?';
          remove.classList.add('danger');
          setTimeout(() => { sure = false; remove.textContent = 'Remove'; remove.classList.remove('danger'); }, 3000);
          return;
        }
        change('pack-change', { name: pack.name, action: 'remove' }, `Removed ${pack.name}`);
      } }, 'Remove');
      const move = (action, label, off) => h('button', { class: 'btn small', disabled: off, title: label,
        onclick: () => change('pack-change', { name: pack.name, action }) }, action === 'up' ? '↑' : '↓');

      return h('div', { class: 'panel pack' + (pack.enabled ? '' : ' disabled'), style: `--i:${i + 1}` },
        h('span', { class: 'order', title: 'Later packs sit on top of earlier ones', text: String(i + 1) }),
        h('div', { class: 'about' },
          h('header', null, h('h3', { text: pack.name }),
            h('span', { class: 'move', style: `--c:${pack.kind === 'file' ? '#6ad48a' : '#4d8dff'}`,
              text: pack.kind === 'file' ? 'Server file' : 'Link' }),
            pack.size >= 0 ? h('small', { text: size(pack.size) }) : null),
          h('p', { class: 'source', text: pack.source, title: pack.source }),
          pack.sha1 ? h('p', { class: 'sha', text: 'SHA-1 ' + pack.sha1 }) : null,
          pack.problem ? h('p', { class: 'problem', text: pack.problem }) : null),
        h('div', { class: 'actions' },
          switchFor(pack.enabled, box => change('pack-change', { name: pack.name, action: box.checked ? 'on' : 'off' }), `Send ${pack.name}`),
          move('up', 'Move down the stack', i === 0),
          move('down', 'Move up the stack', i === data.packs.length - 1),
          remove));
    }

    let kind = 'file';
    function adder() {
      const used = new Set(data.packs.filter(p => p.kind === 'file').map(p => p.source));
      const free = data.found.filter(f => !used.has(f));
      const name = h('input', { type: 'text', placeholder: 'Short name, like hud', maxlength: 40, 'aria-label': 'Name' });
      const url = h('input', { type: 'text', placeholder: 'https://…/pack.zip', maxlength: 400, 'aria-label': 'Link' });
      const sha1 = h('input', { type: 'text', placeholder: 'SHA-1 of that file (40 characters)', maxlength: 40, 'aria-label': 'SHA-1' });
      const file = h('select', { 'aria-label': 'File' }, free.length
        ? free.map(f => h('option', { value: f }, f))
        : [h('option', { value: '' }, 'No other packs found in the plugins folder')]);
      const suggest = () => {
        if (kind === 'file' && file.value) {
          name.value = file.value.split('/').pop().replace(/\.zip$/i, '').toLowerCase().replace(/[^a-z0-9_-]+/g, '-').slice(0, 40);
        }
      };
      file.addEventListener('change', suggest);
      const fields = h('div', { class: 'add-fields' });
      const about = h('p', { class: 'locked' });
      const show = () => {
        about.textContent = kind === 'file' ? 'A zip in the plugins folder. This server gives it to players, and sends it again when it changes. The name is only for this list.'
          : 'A zip on another website. The SHA-1 is a code that changes with the file, so players know which one they have. The name is only for this list.';
        fields.replaceChildren(...(kind === 'file' ? [file, name] : [name, url, sha1]));
        suggest();
      };
      const choose = h('div', { class: 'segments' }, [['file', 'A file on the server'], ['url', 'A link']].map(([key, label]) =>
        h('button', { class: key === kind ? 'on' : null, onclick: e => {
          kind = key;
          for (const b of choose.children) b.classList.toggle('on', b === e.currentTarget);
          name.value = '';
          show();
        } }, label)));
      show();
      const add = h('button', { class: 'btn primary', onclick: () => {
        const body = kind === 'file' ? { name: name.value.trim(), file: file.value }
          : { name: name.value.trim(), url: url.value.trim(), sha1: sha1.value.trim() };
        change('pack-add', body, `Added ${body.name}`);
      } }, 'Add pack');
      return h('div', { class: 'panel add', style: `--i:${data.packs.length + 2}` },
        h('h3', { text: 'Add a pack' }), choose, fields, about, add);
    }

    function who() {
      if (!data.players.length) return null;
      const want = data.packs.filter(p => p.enabled && p.sha1).length;
      return h('div', { class: 'panel add', style: `--i:${data.packs.length + 3}` },
        h('h3', { text: 'Players online' }),
        h('div', { class: 'moves' }, data.players.map(p => h('span', {
          class: 'chip' + (p.failed ? ' bad' : ''),
          text: p.failed ? `${p.name}: ${p.failed} failed` : `${p.name}: ${p.loaded} of ${want} loaded`
        }))));
    }

    function draw() {
      page.replaceChildren(...[sending(),
        data.packs.length > 1 ? h('p', { class: 'locked', text: 'Where two packs change the same thing, the lower one in this list counts. The switch says whether a pack is sent.' }) : null,
        ...data.packs.map(card),
        data.packs.length ? null : h('div', { class: 'panel empty', text: 'No packs yet. Add one below.' }),
        adder(), who()].filter(Boolean));
      // Only the first drawing animates in
      setTimeout(() => page.classList.remove('stagger'), 900);
    }

    draw();
    return page;
  }

  // ---------- Badges ----------

  async function badges() {
    let data = await api('badges');
    let group = 'All';
    const page = h('div', { class: 'medal-page' });
    const rowOf = new Map(data.icons.map((one, i) => [one.id, i]));
    const rarity = id => data.rarities.find(r => r.id === id);

    /** One of the drawn pictures, from the sheet that holds them all. */
    const picture = (id, look, size) => h('span', { class: 'medal-pic', role: 'img', 'aria-label': data.icons[rowOf.get(id)]?.name || '',
      style: `--s:${size}px;--row:${rowOf.get(id) ?? 0};--col:${data.rarities.findIndex(r => r.id === look)}` });
    const people = n => `${n} player${n === 1 ? '' : 's'}`;

    /** Sends a change. Returns the answer, or null when the server refused. */
    async function send(path, body, done) {
      try {
        const answer = await api(path, body);
        if (done) toast(done);
        return answer;
      } catch (error) {
        fail(error);
        return null;
      }
    }

    /** A button that only acts on a second press. */
    function careful(label, sure, act, cls = 'btn small ghost') {
      let armed = null;
      const button = h('button', { class: cls, type: 'button', onclick: () => {
        if (armed) { clearTimeout(armed); armed = null; button.textContent = label; button.classList.remove('danger'); act(); return; }
        button.textContent = sure;
        button.classList.add('danger');
        armed = setTimeout(() => { armed = null; button.textContent = label; button.classList.remove('danger'); }, 3000);
      } }, label);
      return button;
    }

    function card(one, i) {
      const rare = rarity(one.rarity);
      const has = one.count ? `${people(one.count)} (${one.share < 0.01 ? 'under 1' : Math.round(one.share * 100)}%)` : 'Nobody has it yet';
      return h('article', { class: 'panel medal' + (one.over ? ' over' : ''), style: `--i:${i};--c:${rare.color}` },
        picture(one.icon, one.rarity, 64),
        h('div', { class: 'about' },
          h('h3', { style: `color:${one.color}`, text: one.name }),
          h('div', { class: 'moves' },
            h('span', { class: 'move', style: `--c:${rare.color}`, text: rare.label }),
            one.secret ? h('span', { class: 'move', style: '--c:#9a94a8', text: 'Secret' }) : null,
            one.item ? h('span', { class: 'move', style: '--c:#63d8f0', text: pretty(one.item.toLowerCase()) }) : null),
          h('p', { text: one.task }),
          one.timing ? h('p', { class: 'timing', text: one.timing }) : null),
        h('footer', null,
          h('button', { class: 'btn small', onclick: () => holders(one) }, has),
          h('button', { class: 'btn small', onclick: () => editor(one) }, 'Edit')));
    }

    // ---- Who has it ----

    async function holders(one) {
      let list;
      try { list = (await api('badge-holders?id=' + encodeURIComponent(one.id))).holders; } catch (error) { fail(error); return; }
      const body = h('div', { class: 'holders' });
      const name = h('input', { type: 'text', maxlength: 16, placeholder: 'Player name', list: 'medal-players', 'aria-label': 'Player name' });
      const day = time => new Date(time).toLocaleDateString(undefined, { day: 'numeric', month: 'long', year: 'numeric' });

      const changed = answer => {
        if (!answer) return;
        list = answer.holders;
        fill();
        api('badges').then(fresh => { data = fresh; draw(); }).catch(() => { /* the numbers catch up later */ });
      };
      const fill = () => body.replaceChildren(...(list.length ? list.map(holder => h('div', { class: 'holder' },
        h('strong', { text: holder.name }),
        h('small', { text: holder.since ? 'Earned ' + day(holder.since) : '' }),
        careful('Take', 'Really take it?', async () =>
          changed(await send('badge-take', { id: one.id, player: holder.id }, `Taken from ${holder.name}`)))))
        : [h('p', { class: 'empty', text: 'Nobody has it yet.' })]));
      fill();

      openModal(h('form', { class: 'sheet', onsubmit: async event => {
        event.preventDefault();
        const player = name.value.trim();
        if (!player) { name.focus(); return; }
        const answer = await send('badge-give', { id: one.id, player }, `Given to ${player}`);
        if (answer) name.value = '';
        changed(answer);
      } },
      h('div', { class: 'medal-head' }, picture(one.icon, one.rarity, 48), h('h2', { style: `color:${one.color}`, text: one.name })),
      h('div', { class: 'give' }, name, h('button', { class: 'btn primary', type: 'submit' }, 'Give it')),
      h('datalist', { id: 'medal-players' }, data.players.map(p => h('option', { value: p }))),
      h('p', { class: 'locked', text: 'Anyone who has been on the server can get it. Players who are away hear about it when they join.' }),
      body), { medium: true });
      name.focus();
    }

    // ---- Making and changing one ----

    function editor(one) {
      const now = one || { name: '', color: '#ffd24d', description: '', rarity: 'rare', how: 'given', icon: 'star', group: 'All' };
      const box = (label, input, help, wide) => h('div', { class: 'field' + (wide ? ' wide' : '') }, h('label', { text: label }), input, helpFor(help));
      const toggle = (label, value) => {
        const input = h('input', { type: 'checkbox', checked: Boolean(value), 'aria-label': label });
        return { input, node: h('div', { class: 'field toggle' }, h('span', { class: 'name', text: label }), h('label', { class: 'switch' }, input, h('i'))) };
      };
      // The browser's own time in the field, the exact moment to the server
      const local = iso => {
        if (!iso) return '';
        const date = new Date(iso);
        return new Date(date - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
      };
      const moment = input => input.value ? new Date(input.value).toISOString() : '';

      const name = h('input', { type: 'text', value: now.name, maxlength: 40, placeholder: 'Night Owl' });
      const color = h('input', { type: 'color', value: now.color });
      const description = h('input', { type: 'text', value: now.description, maxlength: 200, placeholder: 'A line for whoever has it' });
      const rare = options(h('select'), data.rarities.map(r => [r.id, r.label]), now.rarity);
      const how = options(h('select'), data.ways.map(w => [w.id, w.label]), now.how);
      const where = options(h('select'), [['any', 'Any mode'], ...info.modes.map(m => [m.id, m.title])], now.mode || 'any');
      const amount = h('input', { type: 'number', min: 1, step: 'any', value: now.amount ?? 1 });
      const amountLabel = h('label');
      const placeholder = h('input', { type: 'text', value: now.placeholder || '', maxlength: 120, placeholder: '%vault_eco_balance%' });
      const from = h('input', { type: 'datetime-local', value: local(now.from) });
      const until = h('input', { type: 'datetime-local', value: local(now.until) });
      const closed = toggle('Closed: nobody can earn it now', now.closed);
      const secret = toggle('Secret until you have it', now.secret);
      const item = h('input', { type: 'text', value: now.item ? now.item.toLowerCase() : '', maxlength: 60, placeholder: 'golden_apple' });

      const whereBox = box('In which mode', where, 'Only what players do in this mode counts.');
      const amountBox = h('div', { class: 'field' }, amountLabel, amount, helpFor('How many it takes. More = harder to earn.'));
      const placeholderBox = box('Placeholder', placeholder, 'Where that number comes from: the placeholder of the other plugin.');
      const follow = fresh => {
        const way = data.ways.find(w => w.id === how.value);
        whereBox.hidden = !way.mode;
        amountBox.hidden = !way.amount;
        amountLabel.textContent = way.amount || '';
        placeholderBox.hidden = way.id !== 'placeholder';
        if (fresh) amount.value = way.usual;
      };
      how.addEventListener('change', () => follow(true));
      follow(false);

      let chosen = now.icon;
      const preview = h('div', { class: 'medal-head' });
      const gallery = h('div', { class: 'gallery' });
      const paint = () => {
        preview.replaceChildren(picture(chosen, rare.value, 64),
          h('h2', { style: `color:${color.value}`, text: name.value.trim() || 'New badge' }));
        gallery.replaceChildren(...data.icons.map(i => h('button', { type: 'button', title: i.name, class: i.id === chosen ? 'on' : null,
          onclick: () => { chosen = i.id; paint(); } }, picture(i.id, rare.value, 32))));
      };
      for (const input of [name, color, rare]) input.addEventListener('input', paint);
      paint();

      const save = async () => {
        if (!name.value.trim()) { name.classList.add('failed'); name.focus(); return; }
        const badge = {
          name: name.value.trim(), color: color.value, description: description.value.trim(), rarity: rare.value, how: how.value,
          mode: where.value, amount: Number(amount.value) || 0, placeholder: placeholder.value.trim(), from: moment(from), until: moment(until),
          closed: closed.input.checked, secret: secret.input.checked, icon: chosen, item: item.value.trim()
        };
        const answer = await send('badge-save', { id: one ? one.id : '', badge }, one ? 'Saved' : 'Your badge is ready');
        if (!answer) return;
        data = answer;
        closeModal();
        draw();
      };

      openModal(h('form', { class: 'sheet', novalidate: true, onsubmit: event => { event.preventDefault(); save(); } },
        preview,
        h('div', { class: 'fields' }, box('Name', name, 'Players see it in /badges and when somebody earns it.'),
          box('Rarity', rare, 'How special it is. It sets the color of the picture, and whether everyone is told.'),
          box('Name colour', color, 'The color of its name, wherever it shows up.'),
          box('Description', description, 'A line under the name, for everyone who looks at the badge.', true)),
        h('div', { class: 'subhead' }, h('strong', { text: 'How it is earned' })),
        h('div', { class: 'fields' }, box('What to do', how, 'What earns a player this badge. Staff can give any badge by hand as well.'),
          whereBox, amountBox, placeholderBox),
        h('div', { class: 'subhead' }, h('strong', { text: 'Limited time' }), h('span', { class: 'locked', text: 'Your own time. Leave both empty for always' })),
        h('div', { class: 'fields' }, box('Starts', from, 'Nobody can earn it before this.'), box('Ends', until, 'Nobody can earn it after this. Whoever has it keeps it.'),
          closed.node, secret.node),
        h('div', { class: 'subhead' }, h('strong', { text: 'Picture' })),
        gallery,
        h('div', { class: 'fields' }, box('Show a normal Minecraft item instead (leave empty for the picture)', item, 'The name the game has for it, like golden_apple.', true)),
        h('div', { class: 'actions' },
          one ? careful('Delete badge', `Delete it for ${one.count ? people(one.count) : 'good'}?`, async () => {
            const answer = await send('badge-delete', { id: one.id }, `Deleted ${one.name}`);
            if (!answer) return;
            data = answer;
            closeModal();
            draw();
          }, 'btn ghost') : null,
          h('button', { class: 'btn primary', type: 'submit' }, 'Save badge'))), { medium: true });
      if (!one) name.focus();
    }

    // ---- The rest of the page ----

    function settingsCard() {
      const save = async patch => {
        const answer = await send('badge-options', { options: Object.assign({}, data.options, patch) }, 'Saved');
        if (answer) data = answer;
        draw();
      };
      const line = (title, help, control) => h('div', { class: 'setting' },
        h('div', null, h('strong', { text: title }), h('p', { class: 'all', text: help })), h('div', { class: 'control' }, control));
      const tell = options(h('select', { 'aria-label': 'Tell everyone' }),
        [...data.rarities.map((r, i) => [r.id, i ? r.label + ' and up' : 'Every badge']), ['never', 'Never']], data.options['announce-from']);
      tell.addEventListener('change', () => save({ 'announce-from': tell.value }));
      const sound = h('input', { type: 'text', value: data.options.sound, maxlength: 200, placeholder: 'No sound', 'aria-label': 'Sound' });
      sound.addEventListener('change', () => save({ sound: sound.value.trim() }));
      const flag = (key, label) => switchFor(data.options[key], b => save({ [key]: b.checked }), label);
      return h('div', { class: 'panel' },
        line('Tell everyone when someone earns', 'The player always hears about it. During a mode the news waits until it is over.', tell),
        line('Show a badge by the name', 'Players pick one of theirs in /badges. It shows in chat and the tab list.', flag('show-by-name', 'Show a badge by the name')),
        line('Count modes that staff stop early', 'Off means a mode has to run to its end to count as survived.', flag('count-stopped-rounds', 'Count stopped modes')),
        line('Sound', 'Played to whoever earns a badge. Empty for none.', sound),
        data.pictures ? null : h('footer', { class: 'pack-foot' }, h('span', { class: 'problem',
          text: 'The pack called badges is not being sent, so players see normal items and stars instead of the pictures. Turn it on under Resource packs.' })));
    }

    let first = true;
    function draw() {
      const groups = ['All', ...new Set(['Modes', 'Challenges', 'From the staff', 'Limited time'].filter(g => data.badges.some(b => b.group === g)))];
      if (!groups.includes(group)) group = 'All';
      const shown = data.badges.filter(b => group === 'All' || b.group === group);
      page.replaceChildren(
        h('div', { class: 'section-title' }, h('h2', { text: `${data.badges.length} badges` }),
          h('div', { class: 'segments' }, groups.map(g => h('button', { class: g === group ? 'on' : null, onclick: () => { group = g; draw(); } }, g))),
          h('div', { class: 'right' }, h('button', { class: 'btn small primary', onclick: () => editor(null) }, 'Make a badge'))),
        shown.length ? h('div', { class: 'medals' + (first ? ' stagger' : '') }, shown.map(card))
          : h('div', { class: 'panel empty', text: 'No badges yet. Make one.' }),
        h('div', { class: 'section-title' }, h('h2', { text: 'For every badge' })),
        settingsCard());
      first = false;
    }

    draw();
    return page;
  }

  // ---------- Updates ----------

  const SEEN = 'cc-updates-seen';

  /** Entries added since this browser last opened the page. */
  function unseen(total) {
    let seen = null;
    try { seen = localStorage.getItem(SEEN); } catch { /* private windows keep nothing */ }
    // The first visit marks only the newest, not the whole history
    return Math.max(0, total - (seen === null ? total - 1 : Number(seen) || 0));
  }

  function badge(count) {
    const link = $('.mode-link[data-mode="updates"]');
    if (!link) return;
    link.querySelector('.badge')?.remove();
    if (count) link.append(h('em', { class: 'badge', title: `${count} new`, text: String(count) }));
  }

  async function updates() {
    const data = await api('updates');
    const fresh = unseen(data.updates.length);
    try { localStorage.setItem(SEEN, String(data.updates.length)); } catch { /* shows as new again */ }
    badge(0);
    if (!data.updates.length) return h('div', { class: 'panel empty', text: 'Nothing has been written down yet.' });

    const day = date => new Date(date + 'T12:00:00').toLocaleDateString(undefined, { day: 'numeric', month: 'long', year: 'numeric' });
    return h('ol', { class: 'log stagger' }, data.updates.map((update, i) =>
      h('li', { class: i < fresh ? 'fresh' : null, style: `--i:${i}` },
        h('article', { class: 'panel' },
          h('header', null,
            h('h3', { text: update.title }),
            i < fresh ? h('span', { class: 'new', text: 'New' }) : null,
            h('time', { datetime: update.date, text: day(update.date) })),
          h('ul', null, update.changes.map(change => h('li', { text: change })))))));
  }

  // ---------- Windows over the page ----------

  let closing = null;
  let onClose = null;

  const modalOpen = () => !$('#modal').hidden;

  function openModal(content, options = {}) {
    closeModal(true);
    const box = $('#modal');
    const shade = h('div', { class: 'shade', onclick: () => closeModal() });
    const size = options.narrow ? ' narrow' : options.medium ? ' medium' : '';
    const frame = h('div', { class: 'box' + size, role: 'dialog', 'aria-modal': 'true' },
      options.narrow ? null : h('button', { class: 'close', title: 'Close', onclick: () => closeModal() }, '✕'),
      content);
    box.replaceChildren(shade, frame);
    box.hidden = false;
    onClose = options.onClose || null;
    document.body.style.overflow = 'hidden';
  }

  function closeModal(now) {
    const box = $('#modal');
    if (box.hidden) return;
    clearTimeout(closing);
    onClose?.();
    onClose = null;
    document.body.style.overflow = '';
    const finish = () => {
      box.hidden = true;
      box.classList.remove('closing');
      box.replaceChildren();
    };
    if (now) { finish(); return; }
    box.classList.add('closing');
    closing = setTimeout(finish, 220);
  }

  // ---------- The preview window ----------

  /** Whom an attack is for, and the button that has it happen to them. */
  async function targets(attack) {
    let players = info.players;
    try { players = (await api('state')).players; } catch { /* the older list will do */ }
    const select = h('select', { 'aria-label': 'Player' }, players.map(name =>
      h('option', { value: name, selected: name === info.who }, name)));
    const button = h('button', { class: 'btn primary', disabled: !players.length, onclick: async () => {
      try {
        await api('try', { mode: at.mode, id: attack.id, player: select.value });
        toast(`${attack.name} is heading for ${select.value}`);
      } catch (error) { fail(error); }
    } }, players.length ? 'Throw it' : 'Nobody is online');
    return [select, button];
  }

  /** A small window for an attack that can only be looked at in the game. */
  async function tryOut(attack) {
    const [select, button] = await targets(attack);
    openModal(h('div', { class: 'sheet' },
      h('h2', { text: attack.name }),
      h('p', { text: attack.howTo }),
      h('div', { class: 'give' }, select, button),
      h('p', { class: 'locked', text: 'The giant does it right away, from where it is. The night has to be running for that, and whoever you pick has to take part in it.' })), { medium: true });
  }

  async function preview(attack) {
    showcase?.pause();
    const [select, throwIt] = await targets(attack);

    const screen = h('div', { class: 'screen3d' });
    const playButton = h('button', { class: 'btn primary icon', title: 'Play or pause' });
    const range = h('input', { type: 'range', min: 0, max: 100, step: 1, value: 0, 'aria-label': 'Time' });
    const warnZone = h('div', { class: 'warnzone' });
    const marks = h('div');
    const clock = h('span', { class: 'clock' });
    let view = null;
    let seed = 1;
    let dodge = true;
    let scrubbing = false;
    let shownPlaying = null;

    const setPlayIcon = playing => {
      if (playing === shownPlaying) return;
      shownPlaying = playing;
      playButton.replaceChildren(icon(playing ? 'pause' : 'play'));
    };

    async function load() {
      try {
        const data = await api(`preview?mode=${at.mode}&id=${encodeURIComponent(attack.id)}&seed=${seed}&dodge=${dodge ? 1 : 0}`);
        if (!view) return;
        view.load(data);
        range.max = data.ticks - 1;
        warnZone.style.width = Math.min(100, data.warn / data.ticks * 100) + '%';
        marks.replaceChildren(...data.hitTicks.map(t => h('div', { class: 'hitmark', style: `left:${t / (data.ticks - 1) * 100}%` })));
        if (!attack.film && dodge && data.hitTicks.length) toast('The stand-in got caught on this layout', true);
      } catch (error) { fail(error); }
    }

    function choice(labels, selected, pick) {
      const group = h('div', { class: 'segments' });
      group.append(...labels.map(([label, value]) => h('button', {
        class: value === selected ? 'on' : null,
        onclick: e => {
          for (const b of group.children) b.classList.toggle('on', b === e.currentTarget);
          pick(value);
        }
      }, label)));
      return group;
    }

    playButton.addEventListener('click', () => (view.playing ? view.pause() : view.play()));
    range.addEventListener('pointerdown', () => { scrubbing = true; view.pause(); });
    range.addEventListener('pointerup', () => { scrubbing = false; });
    range.addEventListener('input', () => { view.pause(); view.seek(Number(range.value)); });

    const content = h('div', { class: 'viewer' },
      screen,
      h('div', { class: 'side' },
        h('h2', { text: attack.name }),
        h('p', { text: attack.howTo }),
        h('div', { class: 'moves' }, (attack.moves || []).map(move =>
          h('span', { class: 'move', style: `--c:${MOVES[move][1]}`, text: MOVES[move][0] }))),
        attack.film ? null : h('div', { class: 'block' }, h('small', { text: 'Stand-in player' }),
          choice([['Dodges it', true], ['Ignores it', false]], true, value => { dodge = value; load(); })),
        h('div', { class: 'block' }, h('small', { text: 'Playback speed' }),
          choice([['¼×', 0.25], ['½×', 0.5], ['1×', 1], ['2×', 2]], 1, value => { view.speed = value; view.play(); })),
        attack.film ? null : h('button', { class: 'btn', onclick: () => { seed++; load(); } }, icon('dice'), 'Another layout'),
        h('div', { class: 'block' }, h('small', { text: 'Try it on me' }), select, throwIt),
        h('p', { class: 'locked', text: 'Drag to turn, scroll to zoom. Red marks on the timeline are hits.'
          + (attack.film ? ' This was filmed in the game with a stand-in player who does nothing about it.' : '') })),
      h('div', { class: 'transport' },
        playButton,
        h('button', { class: 'btn icon', title: 'From the start', onclick: () => view.restart() }, icon('restart')),
        h('div', { class: 'timeline' }, warnZone, range, marks),
        clock));

    openModal(content, {
      onClose: () => {
        view?.destroy();
        view = null;
        showcase?.play();
      }
    });
    setPlayIcon(true);
    // One turn of the page so the screen has a size; it may be closed again by then
    await new Promise(resolve => setTimeout(resolve, 0));
    if (!screen.isConnected) return;
    view = CCPreview.create(screen, {
      loop: true,
      onTick: s => {
        setPlayIcon(s.playing);
        if (!scrubbing) range.value = Math.floor(s.tick);
        range.style.setProperty('--fill', s.tick / Math.max(1, s.ticks - 1) * 100 + '%');
        clock.textContent = `${(s.tick / 20).toFixed(1)}s / ${(s.ticks / 20).toFixed(1)}s`;
      }
    });
    load();
  }

  // ---------- Drifting embers behind everything ----------

  function backdrop() {
    const canvas = $('#backdrop');
    const ctx = canvas.getContext('2d');
    if (!ctx || matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    let width, height, colour = '#e8873a', frame = 0;
    const size = () => { width = canvas.width = innerWidth; height = canvas.height = innerHeight; };
    size();
    addEventListener('resize', size);
    const spark = anywhere => ({
      x: Math.random() * width, y: anywhere ? Math.random() * height : height + 10,
      r: 0.6 + Math.random() * 1.8, rise: 0.12 + Math.random() * 0.45, sway: Math.random() * 6.28
    });
    const sparks = Array.from({ length: Math.min(70, Math.round(width / 22)) }, () => spark(true));
    const links = Array.from({ length: 7 }, () => ({
      x: Math.random() * width, y: Math.random() * height, turn: Math.random() * 3.14,
      spin: (Math.random() - 0.5) * 0.004, fall: 0.08 + Math.random() * 0.12, scale: 0.7 + Math.random() * 1.3
    }));

    (function draw() {
      requestAnimationFrame(draw);
      // Nothing to do while a window covers it: the 3D view gets the whole frame
      if (document.hidden || modalOpen()) return;
      if (frame++ % 30 === 0) colour = getComputedStyle(document.documentElement).getPropertyValue('--accent').trim() || colour;
      ctx.clearRect(0, 0, width, height);
      ctx.strokeStyle = colour;
      ctx.lineWidth = 3;
      ctx.globalAlpha = 0.055;
      for (const link of links) {
        link.y += link.fall;
        link.turn += link.spin;
        if (link.y > height + 60) { link.y = -60; link.x = Math.random() * width; }
        ctx.save();
        ctx.translate(link.x, link.y);
        ctx.rotate(link.turn);
        ctx.scale(link.scale, link.scale);
        for (const offset of [-12, 12]) {
          ctx.beginPath();
          ctx.roundRect(offset - 17, -9, 34, 18, 9);
          ctx.stroke();
        }
        ctx.restore();
      }
      ctx.fillStyle = colour;
      sparks.forEach((s, i) => {
        s.y -= s.rise;
        s.sway += 0.012;
        s.x += Math.sin(s.sway) * 0.25;
        if (s.y < -10) sparks[i] = spark(false);
        ctx.globalAlpha = (0.2 + 0.22 * Math.sin(s.sway * 3)) * Math.min(1, s.y / (height * 0.6));
        ctx.beginPath();
        ctx.arc(s.x, s.y, s.r, 0, 6.283);
        ctx.fill();
      });
      ctx.globalAlpha = 1;
    })();
  }

  // ---------- Page-wide ----------

  for (const tab of document.querySelectorAll('.tabs button')) {
    tab.addEventListener('click', () => { location.hash = `#/${at.mode}/${tab.dataset.tab}`; });
  }
  addEventListener('hashchange', () => {
    // A fresh sign-in link pasted into an open panel
    if (location.hash.startsWith('#t=')) location.reload();
    else route();
  });
  addEventListener('resize', () => { if (info) { moveInk(); } });
  addEventListener('keydown', e => { if (e.key === 'Escape') closeModal(); });
  addEventListener('pointerdown', e => {
    const button = e.target.closest?.('.btn');
    if (!button || button.disabled) return;
    const box = button.getBoundingClientRect();
    const size = Math.max(box.width, box.height);
    const ripple = h('span', { class: 'ripple',
      style: `width:${size}px;height:${size}px;left:${e.clientX - box.left - size / 2}px;top:${e.clientY - box.top - size / 2}px` });
    button.append(ripple);
    setTimeout(() => ripple.remove(), 600);
  });
  $('#signout').addEventListener('click', async () => {
    try { await api('logout', {}); } catch { /* signed out either way */ }
    showSignIn('You are signed out. Run /cc panel for a new link.');
  });

  boot();
})();
