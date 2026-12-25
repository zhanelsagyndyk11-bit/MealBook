"use strict";
const $ = (s) => document.querySelector(s),
  esc = (v) =>
    String(v ?? "")
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;")
      .replaceAll("'", "&#39;");
const state = Object.assign(
  {
    lang: 0,
    dark: false,
    name: "",
    own: [],
    hidden: [],
    deleted: [],
    saved: [],
    ratings: {},
    plan: {},
    serves: {},
    checks: {},
    timer: null,
  },
  JSON.parse(localStorage.meal2 || "{}"),
);
const S = state,
  native = window.Cookbook;
if (!localStorage.meal2)
  S.saved = JSON.parse(localStorage.mbSaved || "[]")
    .map((i) => catalog[i]?.id)
    .filter(Boolean);
if (native) S.saved = JSON.parse(native.savedIds());
let tab = 0,
  view = "",
  current = "",
  unlocked = false,
  cat = 0,
  q = "",
  max = 0,
  order = 0,
  slot = "",
  editing = "",
  adminEdit = false;
const tr = (k, r) => (S.lang ? r : k),
  lang = (a) => a[S.lang],
  save = () => (localStorage.meal2 = JSON.stringify(S));
const cats = () =>
  tr(
    [
      "Барлығы",
      "Таңғы ас",
      "Түскі ас",
      "Кешкі ас",
      "Десерт",
      "Салат пен тіскебасар",
    ],
    ["Все", "Завтрак", "Обед", "Ужин", "Десерт", "Салаты и закуски"],
  );
const days = () =>
  tr(
    "Дүйсенбі Сейсенбі Сәрсенбі Бейсенбі Жұма Сенбі Жексенбі",
    "Понедельник Вторник Среда Четверг Пятница Суббота Воскресенье",
  ).split(" ");
function all() {
  return [
    ...S.own,
    ...catalog.filter((m) => !S.own.some((x) => x.id === m.id)),
  ].filter((m) => !S.deleted.includes(m.id));
}
const visible = () => all().filter((m) => !S.hidden.includes(m.id)),
  find = (id) => all().find((m) => m.id === id),
  has = (id) => S.saved.includes(id),
  people = (id) => S.serves[id] || 2;
const photo = (m) => (m.id.length <= 5 ? m.id + ".jpg" : "icon.png");
const btn = (label, action, cls = "") =>
  '<button type="button" class="' +
  cls +
  '" onclick="' +
  action +
  '">' +
  label +
  "</button>";
const options = (arr, n) =>
  arr
    .map(
      (v, i) =>
        '<option value="' +
        i +
        '" ' +
        (Number(n) === i ? "selected" : "") +
        ">" +
        esc(v) +
        "</option>",
    )
    .join("");
const act = (name, id) => name + "('" + id + "')";
const parts = (m, locale = S.lang) =>
  m.parts.map(([k, n]) => [
    foods[k] ? foods[k][0][locale] : k.slice(1),
    (n * people(m.id)) / 2,
  ]);
const gram = (n) => Number(n.toFixed(1)) + " г";
function sync(m, on) {
  if (
    native &&
    !native.update(
      JSON.stringify({
        id: m.id,
        name: m.title[0],
        steps: m.steps[0],
        parts: parts(m, 0).map(([p, n]) => [p, gram(n)]),
      }),
      on,
    )
  ) {
    alert(tr("Room қатесі", "Ошибка Room"));
    return false;
  }
  return true;
}
function fav(id) {
  const m = find(id);
  if (!sync(m, !has(id))) return;
  S.saved = has(id) ? S.saved.filter((x) => x !== id) : [...S.saved, id];
  save();
  render();
}
function servings(id, d) {
  const prev = people(id);
  S.serves[id] = Math.max(1, Math.min(20, prev + d));
  if (has(id) && !sync(find(id), true)) S.serves[id] = prev;
  save();
  render();
}
function go(t, v = "", id = "") {
  if (t !== 4 || v === "") unlocked = false;
  tab = t;
  view = v;
  current = id;
  render();
  window.scrollTo(0, 0);
}
function detail(id) {
  go(tab, "detail", id);
}
function resetFilters() {
  cat = 0;
  q = "";
  max = 0;
  order = 0;
  render();
}
const icons = [
  "M10 3a7 7 0 1 0 .01 14A7 7 0 0 0 10 3M15 15l6 6",
  "M12 21L3 12C-3 4 8 0 12 7C16 0 27 4 21 12Z",
  "M4 5h16v16H4zM4 10h16M8 3v4M16 3v4M8 15h3",
  "M5 7h14l2 14H3ZM9 9V6a3 3 0 0 1 6 0v3",
  "M12 3a4 4 0 1 0 .01 8A4 4 0 0 0 12 3M4 21a8 7 0 0 1 16 0Z",
];
function render() {
  document.documentElement.lang = tr("kk", "ru");
  document.body.classList.toggle("dark", S.dark);
  $("header").innerHTML =
    '<img alt="" src="icon.png"><strong>MealBook</strong>' +
    btn(tr("RU", "ҚАЗ"), "S.lang=1-S.lang;save();render()") +
    btn(S.dark ? "☀" : "☾", "S.dark=!S.dark;save();render()");
  $("nav").innerHTML = tr(
    ["Іздеу", "Кітап", "Жоспар", "Сатып алу", "Профиль"],
    ["Поиск", "Книга", "План", "Покупки", "Профиль"],
  )
    .map((s, i) =>
      btn(
        '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-linejoin="round" stroke-linecap="round" stroke-width="1.8"><path d="' +
          icons[i] +
          '"/></svg>' +
          s,
        "go(" + i + ")",
        tab === i ? "on" : "",
      ),
    )
    .join("");
  $("main").innerHTML =
    view === "detail"
      ? recipe(find(current))
      : view === "admin"
        ? admin()
        : view === "edit"
          ? editor()
          : [home, book, plan, shop, profile][tab]();
  if ($("#grid")) cards();
  tick();
}
function home() {
  const m = visible().find((m) => m.id === "52772") || visible()[0];
  return (
    (m
      ? '<div class="hero"><img src="' +
        photo(m) +
        '" alt=""><b>' +
        tr("Бүгінгі ұсыныс", "Советуем сегодня") +
        "</b><h1>" +
        esc(lang(m.title)) +
        "</h1>" +
        btn(tr("Рецептті ашу", "Открыть рецепт") + " →", act("detail", m.id)) +
        "</div>"
      : "") +
    '<input type=search aria-label="' +
    tr("Іздеу", "Поиск") +
    '" placeholder="' +
    tr("Мысалы, тауық, күріш", "Например, курица, рис") +
    '" value="' +
    esc(q) +
    '" oninput="q=this.value;cards()">' +
    '<div class="chips">' +
    cats()
      .map((c, i) =>
        btn(c, "cat=" + i + ";render()", cat === i ? "active" : ""),
      )
      .join("") +
    '</div><div class=row><select aria-label="Минут" onchange="max=+this.value;cards()">' +
    options([tr("Уақыт", "Время"), "≤ 15 мин", "≤ 25 мин", "≤ 40 мин"], max) +
    '</select><select aria-label="Sort" onchange="order=+this.value;cards()">' +
    options(
      tr(
        ["Ретімен", "Ең жылдам", "Бағасы жоғары"],
        ["По порядку", "Быстрые", "По оценке"],
      ),
      order,
    ) +
    '</select></div><h2 id="num"></h2><div class=grid id=grid></div><p class=muted>' +
    tr("Суреттер", "Фотографии") +
    " · TheMealDB</p>"
  );
}
function book() {
  return (
    "<h1>" +
    tr("Менің кітабым", "Моя книга") +
    "</h1>" +
    btn(
      tr("+ Өз рецептіңді қос", "+ Добавить рецепт"),
      "edit()",
      "primary fill",
    ) +
    "<h2 id=num></h2><div class=grid id=grid></div>"
  );
}
function cards() {
  const keys = q
    .toLowerCase()
    .split(/[,;]+/)
    .map((w) => w.trim())
    .filter(Boolean)
    .map(
      (w) =>
        ({
          chicken: "тауық",
          rice: "күріш",
          egg: "жұмыртқа",
          beef: "сиыр",
          tomato: "қызанақ",
          potato: "картоп",
        })[w] || w,
    );
  const list = visible().filter((m) => {
    if (tab === 1) return has(m.id) || m.id.length > 5;
    const text = [
      ...m.title,
      ...m.parts.map(([k]) => foods[k]?.[0].join(" ") || k),
    ]
      .join(" ")
      .toLowerCase();
    return (
      (!cat || cat === m.cat) &&
      (!max || m.time <= [0, 15, 25, 40][max]) &&
      keys.every((k) => text.includes(k))
    );
  });
  if (!tab && order)
    list.sort((a, b) =>
      order === 1
        ? a.time - b.time
        : (S.ratings[b.id] || 0) - (S.ratings[a.id] || 0),
    );
  $("#num").textContent = tr("Рецепттер", "Рецепты") + " · " + list.length;
  $("#grid").innerHTML =
    list
      .map(
        (m) =>
          "<article>" +
          btn(
            '<img loading="lazy" alt="" src="' +
              photo(m) +
              '"><span><strong>' +
              esc(lang(m.title)) +
              "</strong><small>" +
              m.time +
              " мин · " +
              m.parts.length +
              tr(" өнім", " прод.") +
              (S.ratings[m.id] ? " · ★ " + S.ratings[m.id] : "") +
              "</small></span>",
            act("detail", m.id),
            "card",
          ) +
          '<button class=heart aria-pressed="' +
          has(m.id) +
          '" aria-label="' +
          tr("Сақтау", "Сохранить") +
          '" onclick="' +
          act("fav", m.id) +
          '">' +
          (has(m.id) ? "♥" : "♡") +
          "</button></article>",
      )
      .join("") ||
    "<p>" +
      (tab
        ? tr("Рецептті ♡ арқылы сақтаңыз.", "Нажмите ♡ на рецепте.")
        : tr("Табылмады.", "Ничего не найдено.")) +
      "</p>" +
      btn(tr("Барлығын көру", "Показать все"), "go(0);resetFilters()");
}
function nutrition(m) {
  const a = [0, 0, 0];
  for (const [p, n] of m.parts) {
    if (!foods[p]) return "";
    foods[p][1].forEach((v, i) => (a[i] += (v * n) / 200));
  }
  return (
    "<div class=soft>" +
    tr("1 порцияға шамамен", "Примерно на 1 порцию") +
    " · " +
    Math.round(a[0] * 4 + a[1] * 9 + a[2] * 4) +
    " " +
    tr("ккал", "ккал") +
    "<small>" +
    a
      .map(
        (v, i) =>
          tr(["Ақуыз", "Май", "Көмірсу"], ["Белки", "Жиры", "Углеводы"])[i] +
          " " +
          gram(v),
      )
      .join(" · ") +
    "</small></div>"
  );
}
function recipe(m) {
  const id = m.id;
  return (
    "<div class=row>" +
    btn("← " + tr("Артқа", "Назад"), "go(tab)") +
    btn(
      has(id) ? tr("♥ Сақталды", "♥ Сохранено") : tr("♡ Сақтау", "♡ Сохранить"),
      act("fav", id),
      "primary",
    ) +
    '</div><img alt="" class=cover src="' +
    photo(m) +
    '"><small>' +
    cats()[m.cat] +
    " · " +
    m.time +
    " мин</small><h1>" +
    esc(lang(m.title)) +
    "</h1>" +
    [1, 2, 3, 4, 5]
      .map((n) =>
        btn(
          n <= (S.ratings[id] || 0) ? "★" : "☆",
          "S.ratings[current]=" + n + ";save();render()",
          "star",
        ),
      )
      .join("") +
    nutrition(m) +
    "<section><div class=line><strong>" +
    tr("Адам саны", "Порций") +
    "</strong>" +
    btn("−", "servings(current,-1)") +
    "<b>" +
    people(id) +
    "</b>" +
    btn("+", "servings(current,1)") +
    "</div>" +
    parts(m)
      .map(
        ([p, n]) =>
          "<div class=line><span>" +
          esc(p) +
          "</span><b>" +
          gram(n) +
          "</b></div>",
      )
      .join("") +
    "</section>" +
    "<h2>" +
    tr("Дайындау жолы", "Приготовление") +
    "</h2>" +
    lang(m.steps)
      .split(/\.\s+|\n/)
      .filter(Boolean)
      .map(
        (x, i) =>
          "<div class=step><b>" +
          (i + 1) +
          "</b><span>" +
          esc(x) +
          (/[.!?]$/.test(x) ? "" : ".") +
          "</span></div>",
      )
      .join("") +
    "<section><b>" +
    tr("Таймер · минут", "Таймер · минуты") +
    '</b><div class=row><input aria-label="Минут" id=minutes type=number min=1 max=720 value="' +
    m.time +
    '">' +
    btn(tr("Бастау", "Старт"), "startTimer()", "primary") +
    "</div></section>" +
    btn(
      tr("Аптаға жоспарлау", "Запланировать"),
      'go(2,"pick",current)'.replaceAll('"', "'"),
      "fill primary",
    ) +
    (id.length > 5
      ? btn(tr("Өңдеу", "Изменить"), act("edit", id), "fill") +
        btn(tr("Өшіру", "Удалить"), act("removeMeal", id), "danger fill")
      : "")
  );
}
function startTimer() {
  const n = Number($("#minutes").value);
  if (!Number.isInteger(n) || n < 1 || n > 720) return alert("1–720 мин");
  if (
    S.timer &&
    !confirm(tr("Таймерді ауыстыру керек пе?", "Заменить таймер?"))
  )
    return;
  S.timer = { end: Date.now() + n * 60000 };
  save();
  tick();
}
function pause() {
  const t = S.timer;
  if (t.left) {
    t.end = Date.now() + t.left;
    delete t.left;
  } else t.left = Math.max(1, t.end - Date.now());
  save();
  tick();
}
function tick() {
  const t = S.timer;
  if (!t) {
    $("#clock").innerHTML = "";
    return;
  }
  const r = Math.max(0, Math.ceil((t.left || t.end - Date.now()) / 1000));
  $("#clock").innerHTML =
    "<b>" +
    (r
      ? "◷ " + Math.floor(r / 60) + ":" + String(r % 60).padStart(2, "0")
      : tr("Уақыт бітті!", "Время вышло!")) +
    "</b>" +
    (r ? btn(t.left ? "▶" : "Ⅱ", "pause()") : "") +
    btn("×", "S.timer=null;save();tick()");
}
setInterval(tick, 1000);
function plan() {
  const list = visible();
  const opts = (v) =>
    '<option value="">—</option>' +
    list
      .map(
        (m) =>
          '<option value="' +
          m.id +
          '" ' +
          (m.id === v ? "selected" : "") +
          ">" +
          esc(lang(m.title)) +
          "</option>",
      )
      .join("");
  return (
    "<h1>" +
    tr("Апталық мәзір", "Меню на неделю") +
    "</h1>" +
    (view === "pick"
      ? "<section><b>" +
        esc(lang(find(current).title)) +
        "</b><select id=day>" +
        options(days(), 0) +
        "</select><select id=meal>" +
        options(cats().slice(1, 4), 0) +
        "</select>" +
        btn(
          tr("Жоспарға қосу", "Добавить в план"),
          "assign(3*Number($('#day').value)+Number($('#meal').value),current);go(2)",
          "primary fill",
        ) +
        "</section>"
      : "") +
    btn(
      tr("Аптаның өнімдерін көру", "Продукты на неделю"),
      "go(3,'week')",
      "fill gold",
    ) +
    days()
      .map(
        (d, i) =>
          "<section><b>" +
          d +
          "</b>" +
          cats()
            .slice(1, 4)
            .map((c, j) => {
              const n = i * 3 + j;
              return (
                "<label><small>" +
                c +
                '</small><select onchange="assign(' +
                n +
                ',this.value)">' +
                opts(S.plan[n]) +
                "</select></label>"
              );
            })
            .join("") +
          "</section>",
      )
      .join("") +
    btn(tr("Жоспарды тазарту", "Очистить план"), "clearPlan()", "fill danger")
  );
}
function assign(n, id) {
  if (id) S.plan[n] = id;
  else delete S.plan[n];
  save();
}
function clearPlan() {
  if (confirm(tr("Жоспар тазартылсын ба?", "Очистить меню?"))) {
    S.plan = {};
    save();
    go(2);
  }
}
function basket(week) {
  const sums = new Map();
  for (const id of week ? Object.values(S.plan) : S.saved) {
    const m = find(id);
    if (!m || S.hidden.includes(id)) continue;
    m.parts.forEach(([k, n]) =>
      sums.set(k, (sums.get(k) || 0) + (n * people(id)) / 2),
    );
  }
  return [...sums].map(([k, n]) => [
    foods[k] ? lang(foods[k][0]) : k.slice(1),
    n,
    (week ? "w" : "s") + k + "_" + n,
  ]);
}
function checkAt(i) {
  const key = basket(view === "week")[i][2];
  S.checks[key] = !S.checks[key];
  save();
  render();
}
function shop() {
  const w = view === "week",
    rows = basket(w),
    done = rows.filter((x) => S.checks[x[2]]).length;
  return (
    "<h1>" +
    tr("Сатып алу тізімі", "Список покупок") +
    "</h1><div class=row>" +
    btn(tr("Сақталғандар", "Сохранённые"), "go(3)", w ? "" : "active") +
    btn(tr("Аптаға", "На неделю"), "go(3,'week')", w ? "active" : "") +
    "</div><section><b>" +
    tr("Сатып алынды", "Куплено") +
    " · " +
    done +
    " / " +
    rows.length +
    '</b><progress value="' +
    done +
    '" max="' +
    (rows.length || 1) +
    '"></progress>' +
    (rows
      .map(
        ([p, n, k], i) =>
          '<label class="line ' +
          (S.checks[k] ? "done" : "") +
          '"><input type=checkbox onchange="checkAt(' +
          i +
          ')" ' +
          (S.checks[k] ? "checked" : "") +
          "><span>" +
          esc(p) +
          "</span><b>" +
          gram(n) +
          "</b></label>",
      )
      .join("") ||
      btn(
        w
          ? tr("Жоспар құру", "Составить план")
          : tr("Рецепт іздеу", "Найти рецепт"),
        w ? "go(2)" : "go(0)",
        "fill",
      )) +
    "</section>" +
    (rows.length
      ? btn(tr("Белгілерді тазарту", "Снять отметки"), "clearMarks()", "fill")
      : "")
  );
}
function clearMarks() {
  basket(view === "week").forEach((x) => delete S.checks[x[2]]);
  save();
  render();
}
function profile() {
  return (
    "<h1>" +
    esc(S.name || tr("Менің профилім", "Мой профиль")) +
    '</h1><section><form onsubmit="event.preventDefault();S.name=this.elements.nickname.value.trim();save();render()"><label>' +
    tr("Атыңыз", "Ваше имя") +
    '<input name=nickname maxlength=35 value="' +
    esc(S.name) +
    '"></label><button class="primary fill">' +
    tr("Сақтау", "Сохранить") +
    "</button></form></section>" +
    "<h2>" +
    tr("Статистика", "Статистика") +
    '</h2><section class="row stats">' +
    [visible().length, S.saved.length, Object.keys(S.plan).length]
      .map(
        (n, i) =>
          "<div><b>" +
          n +
          "</b><small>" +
          tr(
            ["Рецепт", "Сақталған", "Жоспарда"],
            ["Рецептов", "Сохранено", "В плане"],
          )[i] +
          "</small></div>",
      )
      .join("") +
    "</section>" +
    btn(tr("+ Рецепт қосу", "+ Добавить рецепт"), "edit()", "fill") +
    btn(
      tr("Админ панелі", "Панель администратора"),
      "go(4,'admin')",
      "fill primary",
    ) +
    "<section><b>MealBook 2.0</b><p>" +
    tr(
      "Профиль мен өзгерістер осы құрылғыда сақталады. Құнарлылық құрамы бойынша шамамен есептеледі. Бір жұмыртқа ≈ 50 г.",
      "Профиль и изменения хранятся на этом устройстве. Пищевая ценность приблизительная. Одно яйцо ≈ 50 г.",
    ) +
    "</p><small>" +
    tr("Суреттер", "Фото") +
    " · TheMealDB</small></section>"
  );
}
async function unlock(form) {
  const value = form.elements.pin.value;
  if (!S.pin && value !== form.elements.repeat.value)
    return alert(tr("PIN сәйкес емес", "PIN не совпадает"));
  const salt =
    S.salt || Array.from(crypto.getRandomValues(new Uint8Array(16))).join("-");
  const enc = new TextEncoder(),
    key = await crypto.subtle.importKey(
      "raw",
      enc.encode(value),
      "PBKDF2",
      false,
      ["deriveBits"],
    );
  const bytes = await crypto.subtle.deriveBits(
    {
      name: "PBKDF2",
      hash: "SHA-256",
      salt: enc.encode(salt),
      iterations: 150000,
    },
    key,
    256,
  );
  const hash = Array.from(new Uint8Array(bytes)).join("-");
  if (!form.isConnected) return;
  if (S.pin && S.pin !== hash) {
    form.reset();
    return alert(tr("PIN қате", "Неверный PIN"));
  }
  S.pin = hash;
  S.salt = salt;
  save();
  unlocked = true;
  render();
}
function admin() {
  const h = "<h1>" + tr("Админ панелі", "Панель администратора") + "</h1>";
  const input =
    '<input required type=password autocomplete=off inputmode=numeric maxlength=8 pattern="[0-9]{4,8}" placeholder="PIN" name=';
  if (!unlocked)
    return (
      h +
      '<section><form onsubmit="event.preventDefault();unlock(this)">' +
      (S.pin
        ? tr("PIN енгізіңіз", "Введите PIN")
        : tr(
            "Осы құрылғыға 4–8 саннан тұратын PIN қойыңыз.",
            "Задайте PIN из 4–8 цифр для этого устройства.",
          )) +
      input +
      "pin>" +
      (S.pin
        ? ""
        : "<label>" +
          tr("Қайталаңыз", "Повторите") +
          input +
          "repeat></label>") +
      '<button class="primary fill">' +
      tr("Кіру", "Войти") +
      "</button></form><small>" +
      tr(
        "Жергілікті басқару. PIN браузердегі деректерді шифрламайды.",
        "Локальное управление. PIN не шифрует данные браузера.",
      ) +
      "</small></section>"
    );
  return (
    h +
    "<div class=row>" +
    btn(tr("Қосу", "Добавить"), "edit('',true)", "primary") +
    btn(tr("Шығу", "Выйти"), "unlocked=false;go(4)") +
    "</div><p>" +
    tr("Жасырылған", "Скрыто") +
    " · " +
    S.hidden.length +
    "</p>" +
    all()
      .map(
        (m) =>
          "<section><b>" +
          esc(lang(m.title)) +
          "</b><div class=row>" +
          btn(tr("Өңдеу", "Изменить"), "edit('" + m.id + "',true)") +
          btn(
            S.hidden.includes(m.id)
              ? tr("Көрсету", "Показать")
              : tr("Жасыру", "Скрыть"),
            act("hideMeal", m.id),
          ) +
          btn(tr("Өшіру", "Удалить"), act("removeMeal", m.id), "danger") +
          "</div></section>",
      )
      .join("") +
    (S.deleted.length
      ? btn(
          tr(
            "Бастапқы рецепттерді қайтару",
            "Вернуть удалённые встроенные рецепты",
          ),
          "S.deleted=[];save();render()",
          "fill",
        )
      : "")
  );
}
function unlink(m) {
  if (has(m.id) && !sync(m, false)) return false;
  S.saved = S.saved.filter((x) => x !== m.id);
  for (const k in S.plan) if (S.plan[k] === m.id) delete S.plan[k];
  return true;
}
function hideMeal(id) {
  if (!unlocked) return;
  if (S.hidden.includes(id)) S.hidden = S.hidden.filter((x) => x !== id);
  else {
    if (
      !confirm(
        tr(
          "Рецепт кітап пен жоспардан алынады. Жасыру керек пе?",
          "Рецепт уйдёт из книги и плана. Скрыть?",
        ),
      ) ||
      !unlink(find(id))
    )
      return;
    S.hidden.push(id);
  }
  save();
  render();
}
function removeMeal(id) {
  if (
    (!unlocked && id.length <= 5) ||
    !confirm(tr("Рецепт өшірілсін бе?", "Удалить рецепт?")) ||
    !unlink(find(id))
  )
    return;
  S.hidden = S.hidden.filter((x) => x !== id);
  S.own = S.own.filter((x) => x.id !== id);
  if (id.length <= 5) S.deleted.push(id);
  delete S.ratings[id];
  delete S.serves[id];
  save();
  go(tab, unlocked ? "admin" : "");
}
function edit(id = "", adminMode = false) {
  if ((adminMode || (id && id.length <= 5)) && !unlocked) return;
  editing = id;
  adminEdit = adminMode;
  go(tab, "edit");
}
function editor() {
  const m = editing ? find(editing) : null;
  const values = m
    ? m.parts
        .map(([k, n]) => (foods[k] ? lang(foods[k][0]) : k.slice(1)) + ": " + n)
        .join("\n")
    : "";
  return (
    btn("← " + tr("Артқа", "Назад"), adminEdit ? "go(4,'admin')" : "go(tab)") +
    "<h1>" +
    tr("Рецепт", "Рецепт") +
    '</h1><form onsubmit="event.preventDefault();writeMeal(this)"><label>' +
    tr("Атауы", "Название") +
    '<input required maxlength=80 name=titleText value="' +
    esc(m ? lang(m.title) : "") +
    '"></label><div class=row><select name=category>' +
    options(cats().slice(1), (m?.cat || 1) - 1) +
    '</select><label>Мин<input type=number name=minute min=1 max=720 required value="' +
    (m?.time || 20) +
    '"></label></div><label>' +
    tr(
      "2 адамға, әр жолға өнім мен грамын жазыңыз",
      "На 2 порции, каждый продукт и граммы с новой строки",
    ) +
    '<textarea required name=items maxlength=2400 placeholder="' +
    tr("Картоп: 300&#10;Пияз: 60", "Картофель: 300&#10;Лук: 60") +
    '">' +
    esc(values) +
    "</textarea></label><label>" +
    tr("Дайындау жолы", "Приготовление") +
    "<textarea required name=method maxlength=4000>" +
    esc(m ? lang(m.steps) : "") +
    '</textarea></label><button class="primary fill">' +
    tr("Сақтау", "Сохранить") +
    "</button></form>"
  );
}
function writeMeal(f) {
  if (adminEdit && !unlocked) return;
  const parts = [];
  for (const row of f.elements.items.value.trim().split("\n")) {
    const match = row
      .trim()
      .match(/^([^:]{1,60}):\s*(\d{1,5}(?:[.,]\d)?)\s*г?$/i);
    if (
      !match ||
      !match[1].trim() ||
      !Number(match[2].replace(",", ".")) ||
      parts.length >= 60
    )
      return alert(
        tr(
          "Үлгі: Картоп: 300. Ең көбі 60 жол.",
          "Пример: Картофель: 300. До 60 строк.",
        ),
      );
    const label = match[1].trim(),
      key =
        Object.keys(foods).find((k) =>
          foods[k][0].some((x) => x.toLowerCase() === label.toLowerCase()),
        ) || "~" + label;
    parts.push([key, Number(match[2].replace(",", "."))]);
  }
  const t = f.elements.titleText.value.trim(),
    s = f.elements.method.value.trim();
  if (!t || !s)
    return alert(tr("Барлық жолдарды толтырыңыз", "Заполните все поля"));
  const prev = editing ? find(editing) : null,
    id = editing || String(Date.now());
  const title = prev ? [...prev.title] : [t, t],
    steps = prev ? [...prev.steps] : [s, s];
  title[S.lang] = t;
  steps[S.lang] = s;
  if (id.length > 5) {
    title.fill(t);
    steps.fill(s);
  }
  const m = {
    id,
    title,
    steps,
    parts,
    cat: +f.elements.category.value + 1,
    time: +f.elements.minute.value,
  };
  const add = has(id) || (!editing && !adminEdit);
  if (add && !sync(m, true)) return;
  if (add && !has(id)) S.saved.push(id);
  S.own = [m, ...S.own.filter((x) => x.id !== id)];
  save();
  if (adminEdit) go(4, "admin");
  else go(1, "detail", id);
}
document.addEventListener("visibilitychange", () => {
  if (document.hidden && unlocked) {
    unlocked = false;
    go(4);
  }
});
save();
render();
