"use strict";

const byId = (id) => document.getElementById(id);
let token = "";
let record = null;
let dirty = false;
let preview = false;
let busy = false;
let frame = 0;
const imageUrls = new Map();

function node(tag, text) {
    const element = document.createElement(tag);
    if (text !== undefined) element.textContent = text;
    return element;
}

function message(text) {
    byId("status").textContent = text;
}

async function request(path, method = "GET", data, expectJson = true) {
    const headers = { Accept: "application/json" };
    if (token) headers.Authorization = "Bearer " + token;
    if (data !== undefined) headers["Content-Type"] = "application/json";
    const response = await fetch(path, {
        method, headers, cache: "no-store",
        body: data === undefined ? undefined : JSON.stringify(data)
    });
    if (response.status === 401) {
        if (path === "/editor/api/session") throw new Error("Неверный ключ владельца.");
        token = "";
        byId("login").hidden = false;
        byId("workspace").hidden = true;
        byId("logout").hidden = true;
        throw new Error("Сессия истекла. Введите ключ владельца заново.");
    }
    if (response.status === 503 && path === "/editor/api/session") {
        throw new Error("Ключ владельца пока не настроен на сервере.");
    }
    if (response.status === 429) throw new Error("Слишком много попыток. Попробуйте позже.");
    if (response.status === 409) throw new Error("Черновик уже изменён, опубликован или не заполнен. Проверьте список и данные.");
    if (!response.ok) throw new Error("Запрос не выполнен (" + response.status + ").");
    return expectJson ? response.json() : response.blob();
}

async function run(action) {
    if (busy) return;
    busy = true;
    try { await action(); }
    catch (error) { message(error.message); }
    finally { busy = false; }
}

function canLeave() {
    return !dirty || window.confirm("В черновике есть несохранённые изменения. Закрыть его?");
}

window.addEventListener("beforeunload", (event) => {
    if (dirty) event.preventDefault();
});

async function updateList() {
    const drafts = await request("/editor/api/drafts");
    const list = byId("tests");
    list.replaceChildren();
    for (const draft of drafts) {
        const row = node("li");
        const button = node("button", (draft.title || "Без названия") +
            (draft.testNumber ? " · №" + draft.testNumber : " · черновик"));
        button.type = "button";
        button.onclick = () => {
            if (canLeave()) run(async () => load(await request("/editor/api/drafts/" + draft.id)));
        };
        row.append(button);
        list.append(row);
    }
}

function load(next) {
    record = next;
    dirty = false;
    preview = Boolean(next.testNumber);
    byId("title").value = record.draft.title;
    byId("document").hidden = false;
    byId("language").value = "es";
    render();
}

byId("login").onsubmit = (event) => {
    event.preventDefault();
    run(async () => {
        const inputs = new FormData(event.currentTarget);
        const accessKey = inputs.get("accessKey").trim();
        byId("login").reset();
        const response = await request("/editor/api/session", "POST", { accessKey });
        token = response.token;
        try { await updateList(); } catch (error) { token = ""; throw error; }
        byId("login").hidden = true;
        byId("workspace").hidden = false;
        byId("logout").hidden = false;
        message("");
    });
};

byId("logout").onclick = () => {
    if (!canLeave()) return;
    run(async () => {
        await request("/editor/api/logout", "POST", undefined, false);
        dirty = false;
        window.location.reload();
    });
};

byId("new").onclick = () => {
    if (busy || !canLeave()) return;
    load({ id: null, draft: { title: "", questions: [], revision: 0 } });
    dirty = true;
    message("");
    byId("title").focus();
};

function inputField(label, value, limit, changed, multiline = false) {
    const wrapper = node("label", label);
    const input = node(multiline ? "textarea" : "input");
    input.value = value;
    input.maxLength = limit;
    input.oninput = () => {
        changed(input.value);
        dirty = true;
    };
    wrapper.append(input);
    return wrapper;
}

function addImage(wrapper, id, renderFrame) {
    if (!id) return;
    const image = node("img");
    image.alt = "Иллюстрация к вопросу";
    if (!imageUrls.has(id)) {
        imageUrls.set(id, request("/editor/api/images/" + id, "GET", undefined, false).then(URL.createObjectURL));
    }
    imageUrls.get(id).then((url) => {
        if (renderFrame === frame) {
            image.src = url;
            wrapper.append(image);
        }
    }).catch(() => message("Не удалось загрузить иллюстрацию."));
}

function addQuestion(question, index, language, renderFrame) {
    const item = node("article");
    item.className = "question";
    item.append(node("h2", "Вопрос " + (index + 1)));
    const original = question.translations.es;
    const text = question.translations[language];
    if (preview) {
        const visible = text || original;
        item.append(node("p", visible?.question || "Текст вопроса пока не заполнен."));
        const options = node("ol");
        for (const [position, option] of (visible?.options ?? []).entries()) {
            options.append(node("li", option + (position === question.correct ? " ✓" : "")));
        }
        item.append(options, node("p", visible?.explanation || ""));
        addImage(item, question.imageId, renderFrame);
        return item;
    }
    const editable = text || { question: "", options: ["", "", ""], explanation: "" };
    function setField(key, value) {
        editable[key] = value;
        question.translations[language] = editable;
    }
    item.append(inputField("Вопрос", editable.question, 2000, (v) => setField("question", v), true));
    for (const [position, label] of ["A", "B", "C"].entries()) {
        item.append(inputField("Вариант " + label, editable.options[position] || "", 500, (v) => {
            editable.options[position] = v;
            setField("options", editable.options);
        }));
    }
    item.append(inputField("Пояснение", editable.explanation, 4000, (v) => setField("explanation", v), true));
    const actions = node("div");
    actions.className = "actions";
    if (language === "es") {
        const label = node("label", "Правильный ответ");
        const choice = node("select");
        for (const [position, value] of ["A", "B", "C"].entries()) {
            const option = node("option", value);
            option.value = position;
            choice.append(option);
        }
        choice.value = question.correct;
        choice.onchange = () => { question.correct = Number(choice.value); dirty = true; };
        label.append(choice);
        const upload = node("label", "Фото JPEG/PNG, до 256 КБ");
        const fileInput = node("input");
        fileInput.type = "file";
        fileInput.accept = "image/jpeg,image/png";
        fileInput.onchange = () => run(async () => {
            const file = fileInput.files[0];
            if (!file) return;
            if (file.size > 256 * 1024) throw new Error("Фото больше 256 КБ.");
            const bytes = new Uint8Array(await file.arrayBuffer());
            const encoded = Array.from(bytes, (byte) => String.fromCharCode(byte)).join("");
            const image = await request("/editor/api/images", "POST", { base64: btoa(encoded) });
            question.imageId = image.id;
            dirty = true;
            render();
        });
        upload.append(fileInput);
        actions.append(label, upload);
        if (question.imageId) {
            const removeImage = node("button", "Убрать фото");
            removeImage.onclick = () => { question.imageId = null; dirty = true; render(); };
            actions.append(removeImage);
        }
        const remove = node("button", "Удалить вопрос");
        remove.onclick = () => {
            if (!busy && window.confirm("Удалить вопрос из черновика?")) {
                record.draft.questions.splice(index, 1);
                dirty = true;
                render();
            }
        };
        actions.append(remove);
    } else if (text) {
        const removeTranslation = node("button", "Убрать перевод");
        removeTranslation.onclick = () => {
            delete question.translations[language];
            dirty = true;
            render();
        };
        actions.append(removeTranslation);
    }
    item.append(actions);
    addImage(item, question.imageId, renderFrame);
    return item;
}

function render() {
    frame++;
    const language = byId("language").value;
    const { questions } = record.draft;
    const published = Boolean(record.testNumber);
    const readOnly = published || preview;
    byId("title").readOnly = readOnly;
    byId("add").hidden = readOnly || language !== "es";
    byId("add").disabled = questions.length >= 30;
    byId("save").hidden = readOnly;
    byId("publish").hidden = published;
    byId("publish").disabled = questions.length !== 30;
    byId("copy").hidden = !published;
    byId("preview").hidden = published;
    byId("preview").textContent = preview ? "К редактированию" : "Предпросмотр";
    byId("preview").setAttribute("aria-pressed", String(preview));
    byId("count").textContent = published ? "Опубликован · тест №" + record.testNumber : questions.length + " из 30 вопросов";
    byId("questions").replaceChildren(...questions.map((question, index) => addQuestion(question, index, language, frame)));
}

byId("language").onchange = render;
byId("title").oninput = () => { record.draft.title = byId("title").value; dirty = true; };
byId("add").onclick = () => {
    if (busy || record.draft.questions.length >= 30) return;
    record.draft.questions.push({ translations: {}, correct: 0 });
    dirty = true;
    render();
};
byId("preview").onclick = () => { preview = !preview; render(); };
byId("copy").onclick = () => {
    const copy = structuredClone(record.draft);
    load({ id: null, draft: { ...copy, revision: 0 } });
    dirty = true;
};

async function save() {
    const url = "/editor/api/drafts" + (record.id ? "/" + record.id : "");
    record = await request(url, record.id ? "PUT" : "POST", record.draft);
    dirty = false;
}

byId("save").onclick = () => run(async () => {
    await save();
    await updateList();
    message("Черновик сохранён.");
});

function incompleteQuestion(question) {
    if (!question.translations.es) return true;
    return Object.values(question.translations).some((text) =>
        !text.question.trim() || !text.explanation.trim() || text.options.length !== 3 ||
        text.options.some((option) => !option.trim())
    );
}

byId("publish").onclick = () => run(async () => {
    if (!record.draft.title.trim()) throw new Error("Добавьте название теста.");
    const incomplete = record.draft.questions.findIndex(incompleteQuestion);
    if (incomplete >= 0) throw new Error("Проверьте вопрос " + (incomplete + 1) + " и его переводы.");
    if (!window.confirm("Опубликовать новый тест для учеников?")) return;
    if (dirty || !record.id) await save();
    const published = await request("/editor/api/drafts/" + record.id + "/publish?revision=" + record.draft.revision, "POST");
    load(published);
    await updateList();
    message("Тест №" + published.testNumber + " опубликован.");
});
