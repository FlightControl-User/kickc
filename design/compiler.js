// The navigation and chapter content also work without scripting.
document.documentElement.classList.add("js");
const toggle = document.querySelector("#toggle");
const nav = document.querySelector("#guide");
toggle.addEventListener("click", () => {
    toggle.setAttribute("aria-expanded", String(nav.classList.toggle("open")));
});
const input = document.querySelector("#find");
const matches = document.querySelector("#matches");
function search() {
    matches.replaceChildren();
    const terms = input.value.toLowerCase().trim().split(/\s+/);
    const active = Boolean(terms[0]);
    matches.hidden = !active;
    nav.hidden = active;
    if (!active) return;
    const hits = guideTopics.filter(([path, title, words]) =>
        terms.every(word => (title.toLowerCase() + " " + words).includes(word)));
    if (!hits.length) matches.textContent = "No matching topics. Try a pass number or class name.";
    for (const [path, title] of hits) {
        const a = document.createElement("a");
        a.href = path;
        a.textContent = title;
        matches.append(a);
    }
}
input.addEventListener("input", search);
input.addEventListener("keydown", event => {
    if (event.key === "Escape") {
        input.value = "";
        search();
    } else if (event.key === "Enter") {
        matches.querySelector("a")?.click();
    }
});
window.addEventListener("pageshow", search);
