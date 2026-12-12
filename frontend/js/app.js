import * as api from "./api.js";
import {
  initShell,
  showError,
  hideError,
  showToast,
  notifySuccess,
  isSignedIn,
  openAuthModal,
  handleAuthExpired
} from "./common.js";

const SAMPLES = {
  vague: {
    name: "",
    text: "Build a modern website quickly"
  },
  detailed: {
    name: "Sunrise Dental Clinic Website",
    text: "Build a 5 pages website (Home, About, Services, Pricing, Contact) for local patients of Sunrise Dental Clinic. Features: contact form and appointment booking calendar. No login needed. We will provide all text and photos, and you will build and deploy on Vercel. Use our logo and brand colours. Must work on mobile. Launch by 15 March 2027 with a budget of $2,500. Done when signed off by Dr. Patel."
  },
  conflict: {
    name: "Shop & Gallery Scope Check",
    text: "We want a clean 3 pages website ASAP, and also add a blog and gallery and shop and booking system. We need it affordable and scalable."
  }
};

const state = {
  activeReview: null,
  briefHistory: [],
  activeFilter: "ALL",
  showAllQuestions: false,
  allProjects: [],
  searchTerm: ""
};

const el = {};

document.addEventListener("DOMContentLoaded", () => {
  initShell();
  cacheWorkspaceElements();
  bindWorkspaceEvents();
  updateCharCount();
  updateAuthGate();
  loadSavedProjects();
});

window.addEventListener("briefready:auth-changed", async () => {
  updateAuthGate();
  if (isSignedIn()) {
    await loadSavedProjects();
    await maybeOpenProjectFromUrl();
  } else {
    state.allProjects = [];
    state.activeReview = null;
    state.briefHistory = [];
    renderSavedProjects([]);
    renderWorkspace();
  }
});

function cacheWorkspaceElements() {
  el.newRequestBtn = document.getElementById("newRequestBtn");
  el.analyzeForm = document.getElementById("analyzeForm");
  el.projectNameInput = document.getElementById("projectNameInput");
  el.requestTextarea = document.getElementById("requestTextarea");
  el.charCount = document.getElementById("charCount");
  el.formValidationError = document.getElementById("formValidationError");
  el.analyzeSaveBtn = document.getElementById("analyzeSaveBtn");
  el.analyzePreviewBtn = document.getElementById("analyzePreviewBtn");
  el.analyzingOverlay = document.getElementById("analyzingOverlay");

  el.guidedProjectType = document.getElementById("projectTypeInput");
  el.guidedDeadline = document.getElementById("deadlineInput");
  el.guidedBudget = document.getElementById("budgetInput");
  el.guidedPages = document.getElementById("pagesInput");
  el.guidedFeatures = document.getElementById("featuresInput");
  el.guidedContentOwner = document.getElementById("contentOwnerInput");
  el.guidedAudience = document.getElementById("audienceInput");

  el.authGate = document.getElementById("authGate");
  el.authGateSignInBtn = document.getElementById("authGateSignInBtn");
  el.authGateSignUpBtn = document.getElementById("authGateSignUpBtn");

  el.savedProjectsList = document.getElementById("savedProjectsList");
  el.refreshProjectsBtn = document.getElementById("refreshProjectsBtn");
  el.projectSearchInput = document.getElementById("projectSearchInput");

  el.reviewWorkspace = document.getElementById("reviewWorkspace");
  el.activeProjectNameInput = document.getElementById("activeProjectNameInput");
  el.activeProjectStatusSelect = document.getElementById("activeProjectStatusSelect");
  el.saveProjectMetaBtn = document.getElementById("saveProjectMetaBtn");
  el.readinessBadge = document.getElementById("readinessBadge");
  el.summaryBar = document.getElementById("summaryBar");
  el.reanalyzeBtn = document.getElementById("reanalyzeBtn");
  el.copyAllBtn = document.getElementById("copyAllBtn");
  el.deleteProjectBtn = document.getElementById("deleteProjectBtn");
  el.duplicateProjectBtn = document.getElementById("duplicateProjectBtn");
  el.shareProjectBtn = document.getElementById("shareProjectBtn");
  el.downloadPdfBtn = document.getElementById("downloadPdfBtn");

  el.originalHighlightedBox = document.getElementById("originalHighlightedBox");
  el.vagueTermsList = document.getElementById("vagueTermsList");
  el.reviewItemsList = document.getElementById("reviewItemsList");
  el.filterTabs = Array.from(document.querySelectorAll(".filter-tab"));

  el.briefVersionMeta = document.getElementById("briefVersionMeta");
  el.briefHistorySelect = document.getElementById("briefHistorySelect");
  el.copyBriefBtn = document.getElementById("copyBriefBtn");
  el.saveBriefBtn = document.getElementById("saveBriefBtn");
  el.briefFieldsContainer = document.getElementById("briefFieldsContainer");
  el.syncMarkdownBtn = document.getElementById("syncMarkdownBtn");
  el.briefMarkdownTextarea = document.getElementById("briefMarkdownTextarea");

  el.deliverablesList = document.getElementById("deliverablesList");
  el.addDeliverableForm = document.getElementById("addDeliverableForm");
  el.newDeliverableInput = document.getElementById("newDeliverableInput");
  el.addDeliverableBtn = document.getElementById("addDeliverableBtn");

  el.questionsList = document.getElementById("questionsList");
  el.toggleAllQuestionsBtn = document.getElementById("toggleAllQuestionsBtn");
  el.copyQuestionsBtn = document.getElementById("copyQuestionsBtn");
}

function bindWorkspaceEvents() {
  el.newRequestBtn.addEventListener("click", () => {
    el.projectNameInput.value = "";
    el.requestTextarea.value = "";
    updateCharCount();
    clearFormValidation();
    el.requestTextarea.focus();
  });

  document.querySelectorAll("[data-sample]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const sample = SAMPLES[btn.dataset.sample];
      if (!sample) return;
      el.projectNameInput.value = sample.name;
      el.requestTextarea.value = sample.text;
      updateCharCount();
      clearFormValidation();
      el.requestTextarea.focus();
    });
  });

  el.requestTextarea.addEventListener("input", () => {
    updateCharCount();
    clearFormValidation();
  });

  el.analyzeForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    await handleAnalyze(true);
  });

  el.analyzePreviewBtn.addEventListener("click", async () => {
    await handleAnalyze(false);
  });

  el.refreshProjectsBtn.addEventListener("click", async () => {
    await loadSavedProjects();
    showToast("Saved projects refreshed.");
  });

  if (el.projectSearchInput) {
    el.projectSearchInput.addEventListener("input", () => {
      state.searchTerm = el.projectSearchInput.value.trim().toLowerCase();
      renderSavedProjects(state.allProjects);
    });
  }

  if (el.authGateSignInBtn) {
    el.authGateSignInBtn.addEventListener("click", () => openAuthModal("login"));
  }
  if (el.authGateSignUpBtn) {
    el.authGateSignUpBtn.addEventListener("click", () => openAuthModal("signup"));
  }

  el.saveProjectMetaBtn.addEventListener("click", handleSaveProjectMeta);
  el.reanalyzeBtn.addEventListener("click", handleReanalyze);
  el.deleteProjectBtn.addEventListener("click", handleDeleteActiveProject);
  el.copyAllBtn.addEventListener("click", handleCopyAll);
  if (el.duplicateProjectBtn) el.duplicateProjectBtn.addEventListener("click", handleDuplicateProject);
  if (el.shareProjectBtn) el.shareProjectBtn.addEventListener("click", handleShareProject);
  if (el.downloadPdfBtn) el.downloadPdfBtn.addEventListener("click", handleDownloadPdf);

  el.filterTabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      state.activeFilter = tab.dataset.filter;
      el.filterTabs.forEach((t) => t.classList.toggle("is-active", t === tab));
      renderReviewItems();
    });
  });

  el.briefHistorySelect.addEventListener("change", () => {
    const selectedVersion = Number(el.briefHistorySelect.value);
    const chosen = state.briefHistory.find((b) => b.version === selectedVersion);
    if (chosen && state.activeReview) {
      state.activeReview.brief = structuredClone(chosen);
      renderBriefEditor();
    }
  });

  el.syncMarkdownBtn.addEventListener("click", () => {
    const fields = collectEditedBriefFields();
    const name = el.activeProjectNameInput.value.trim() || state.activeReview?.projectName || "Project";
    const questions = state.activeReview?.questions || [];
    el.briefMarkdownTextarea.value = composeMarkdownFromFields(name, fields, questions);
    notifySuccess("Markdown brief updated from fields.");
  });

  el.saveBriefBtn.addEventListener("click", handleSaveBrief);
  el.copyBriefBtn.addEventListener("click", handleCopyBrief);

  el.addDeliverableForm.addEventListener("submit", handleAddDeliverable);

  el.toggleAllQuestionsBtn.addEventListener("click", async () => {
    state.showAllQuestions = !state.showAllQuestions;
    el.toggleAllQuestionsBtn.textContent = state.showAllQuestions ? "Show Top 7" : "Show All";
    if (!state.activeReview) return;
    try {
      if (state.activeReview.projectId) {
        const refreshed = await api.getProject(state.activeReview.projectId, state.showAllQuestions);
        state.activeReview = refreshed;
        renderQuestions();
      } else {
        const preview = await api.analyzePreview(state.activeReview.originalRequest, state.showAllQuestions);
        state.activeReview = preview;
        renderQuestions();
      }
    } catch (err) {
      showError(err);
    }
  });

  el.copyQuestionsBtn.addEventListener("click", handleCopyQuestions);
}

function updateCharCount() {
  const len = el.requestTextarea.value.length;
  el.charCount.textContent = `${len.toLocaleString()} / 20,000`;
}

function showFormValidation(msg) {
  el.formValidationError.textContent = msg;
  el.formValidationError.hidden = false;
}

function clearFormValidation() {
  el.formValidationError.textContent = "";
  el.formValidationError.hidden = true;
}

async function handleAnalyze(saveToDb) {
  hideError();
  clearFormValidation();

  const rawText = el.requestTextarea.value.trim();
  const projectName = el.projectNameInput.value.trim();

  if (rawText.length < 10) {
    showFormValidation("Please enter at least 10 characters describing the project request.");
    el.requestTextarea.focus();
    return;
  }

  if (saveToDb && !isSignedIn()) {
    notifySuccess("Create a free account to save and share your brief.");
    openAuthModal("signup");
    return;
  }

  const composed = composeGuidedRequest(rawText);
  if (composed.length > 20000) {
    showFormValidation("Project request and guided details cannot exceed 20,000 characters in total.");
    el.requestTextarea.focus();
    return;
  }

  setAnalyzeLoading(true, saveToDb);
  try {
    const review = saveToDb
      ? await api.createProject(projectName, composed, state.showAllQuestions)
      : await api.analyzePreview(composed, state.showAllQuestions);

    state.activeReview = review;
    if (review.projectId) {
      await loadBriefHistory(review.projectId);
      await loadSavedProjects();
    } else {
      state.briefHistory = [review.brief];
    }
    renderWorkspace();
    el.reviewWorkspace.scrollIntoView({ behavior: "smooth", block: "start" });
    notifySuccess(saveToDb ? `Analysed and saved "${review.projectName}".` : "Preview analysis ready.");
  } catch (err) {
    if (err.status === 401) {
      handleAuthExpired();
      return;
    }
    showError(err);
  } finally {
    setAnalyzeLoading(false, saveToDb);
  }
}

/**
 * Merges the optional guided-detail inputs into the free-text request so the
 * analyzer can treat them as explicit facts instead of guessing.
 */
function composeGuidedRequest(rawText) {
  const details = [
    ["Project type", el.guidedProjectType?.value],
    ["Target deadline", el.guidedDeadline?.value],
    ["Budget", el.guidedBudget?.value?.trim()],
    ["Pages needed", el.guidedPages?.value?.trim()],
    ["Key features", el.guidedFeatures?.value?.trim()],
    ["Content ownership", el.guidedContentOwner?.value],
    ["Target audience", el.guidedAudience?.value?.trim()]
  ].filter(([, value]) => value);

  if (!details.length) {
    return rawText;
  }

  const suffix = details.map(([label, value]) => `${label}: ${value}`).join("\n");
  return `${rawText}\n\nAdditional details\n${suffix}`;
}

function updateAuthGate() {
  if (!el.authGate) return;
  el.authGate.hidden = isSignedIn();
}

function setAnalyzeLoading(loading, saveMode) {
  el.analyzeSaveBtn.disabled = loading;
  el.analyzePreviewBtn.disabled = loading;
  if (el.analyzingOverlay) {
    el.analyzingOverlay.hidden = !loading;
  }
  if (loading) {
    if (saveMode) {
      el.analyzeSaveBtn.textContent = "Analysing…";
    } else {
      el.analyzePreviewBtn.textContent = "Analysing…";
    }
  } else {
    el.analyzeSaveBtn.textContent = "Generate My Brief";
    el.analyzePreviewBtn.textContent = "Preview Only (No Save)";
  }
}

async function loadSavedProjects() {
  if (!isSignedIn()) {
    state.allProjects = [];
    renderSavedProjects([]);
    return;
  }
  try {
    const page = await api.listProjects(0, 20);
    state.allProjects = page.content || [];
    renderSavedProjects(state.allProjects);
  } catch (err) {
    state.allProjects = [];
    renderSavedProjects([]);
    if (err.status === 401) {
      handleAuthExpired();
    } else if (err.isNetworkError) {
      showError(err);
    }
  }
}

function renderSavedProjects(projects) {
  el.savedProjectsList.replaceChildren();

  if (!isSignedIn()) {
    const empty = document.createElement("p");
    empty.className = "muted";
    empty.textContent = "Sign in to see your saved projects. Your briefs stay private to your account.";
    el.savedProjectsList.append(empty);
    return;
  }

  const term = state.searchTerm;
  const visible = term
    ? projects.filter((p) => (p.projectName || "").toLowerCase().includes(term))
    : projects;

  if (!visible.length) {
    const empty = document.createElement("p");
    empty.className = "muted";
    empty.textContent = projects.length
      ? "No projects match your search."
      : "No saved projects yet. Describe your idea and click Generate My Brief.";
    el.savedProjectsList.append(empty);
    return;
  }

  visible.forEach((proj) => {
    const card = document.createElement("article");
    card.className = "saved-project-card";
    if (state.activeReview && state.activeReview.projectId === proj.id) {
      card.classList.add("is-active");
    }

    const title = document.createElement("h4");
    title.className = "saved-project-title";
    title.textContent = proj.projectName;

    const meta = document.createElement("div");
    meta.className = "saved-project-meta";

    const statusSpan = document.createElement("span");
    statusSpan.textContent = proj.status;
    const countsSpan = document.createElement("span");
    const s = proj.summary || { confirmed: 0, unclear: 0, missing: 0 };
    countsSpan.textContent = `${s.confirmed} confirmed · ${s.unclear} unclear · ${s.missing} missing`;
    meta.append(statusSpan, countsSpan);

    const actions = document.createElement("div");
    actions.className = "saved-project-actions";

    const openBtn = document.createElement("button");
    openBtn.type = "button";
    openBtn.className = "btn btn-secondary btn-xs";
    openBtn.textContent = "Open";
    openBtn.addEventListener("click", () => openProject(proj.id));

    const delBtn = document.createElement("button");
    delBtn.type = "button";
    delBtn.className = "btn btn-danger btn-xs";
    delBtn.textContent = "Delete";
    delBtn.addEventListener("click", () => handleDeleteProjectById(proj.id, proj.projectName));

    actions.append(openBtn, delBtn);
    card.append(title, meta, actions);
    el.savedProjectsList.append(card);
  });
}

async function openProject(projectId) {
  hideError();
  try {
    const review = await api.getProject(projectId, state.showAllQuestions);
    state.activeReview = review;
    await loadBriefHistory(projectId);
    renderWorkspace();
    await loadSavedProjects();
    el.reviewWorkspace.scrollIntoView({ behavior: "smooth", block: "start" });
    notifySuccess(`Loaded project "${review.projectName}".`);
  } catch (err) {
    if (err.status === 401) {
      handleAuthExpired();
      return;
    }
    showError(err);
  }
}

async function loadBriefHistory(projectId) {
  try {
    state.briefHistory = await api.getBriefHistory(projectId);
  } catch {
    state.briefHistory = state.activeReview?.brief ? [state.activeReview.brief] : [];
  }
}

function renderWorkspace() {
  const review = state.activeReview;
  if (!review) {
    el.reviewWorkspace.hidden = true;
    return;
  }
  el.reviewWorkspace.hidden = false;

  const isSaved = Boolean(review.projectId);
  el.activeProjectNameInput.value = review.projectName || "";
  el.activeProjectStatusSelect.value = review.status || "DRAFT";
  el.activeProjectNameInput.disabled = !isSaved;
  el.activeProjectStatusSelect.disabled = !isSaved;
  el.saveProjectMetaBtn.disabled = !isSaved;
  el.reanalyzeBtn.disabled = !isSaved;
  el.deleteProjectBtn.disabled = !isSaved;
  if (el.duplicateProjectBtn) el.duplicateProjectBtn.disabled = !isSaved;
  if (el.downloadPdfBtn) el.downloadPdfBtn.disabled = false;
  el.saveBriefBtn.disabled = !isSaved;
  el.newDeliverableInput.disabled = !isSaved;
  el.addDeliverableBtn.disabled = !isSaved;

  renderSummaryBar();
  renderHighlightedOriginal();
  renderVagueTerms();
  renderReviewItems();
  renderBriefHistoryDropdown();
  renderBriefEditor();
  renderDeliverables();
  renderQuestions();
}

function renderSummaryBar() {
  const s = state.activeReview.summary || { confirmed: 0, unclear: 0, missing: 0 };
  const total = s.confirmed + s.unclear + s.missing;
  const readiness = total > 0 ? Math.round(((s.confirmed + s.unclear * 0.35) / total) * 100) : 0;

  if (el.readinessBadge) {
    el.readinessBadge.replaceChildren();
    el.readinessBadge.append(document.createTextNode("Readiness Score: "));
    const pct = document.createElement("span");
    pct.textContent = `${readiness}%`;
    el.readinessBadge.append(pct);
  }

  el.summaryBar.replaceChildren(
    makeBadge(`Confirmed: ${s.confirmed}`, "badge--confirmed"),
    makeBadge(`Unclear: ${s.unclear}`, "badge--unclear"),
    makeBadge(`Missing: ${s.missing}`, "badge--missing")
  );
}

function makeBadge(text, modifierClass) {
  const span = document.createElement("span");
  span.className = `badge ${modifierClass}`;
  span.textContent = text;
  return span;
}

function renderHighlightedOriginal() {
  const review = state.activeReview;
  const text = review.originalRequest || "";
  el.originalHighlightedBox.replaceChildren();

  const candidateSpans = [];
  (review.items || []).forEach((item, idx) => {
    if (
      item.sourceQuote != null &&
      typeof item.startIndex === "number" &&
      typeof item.endIndex === "number" &&
      item.startIndex >= 0 &&
      item.endIndex <= text.length &&
      item.startIndex < item.endIndex
    ) {
      candidateSpans.push({
        key: `item-${item.category}-${idx}`,
        start: item.startIndex,
        end: item.endIndex,
        kind: item.status === "CONFIRMED" ? "confirmed" : "unclear",
        label: `${item.label} (${item.status})`
      });
    }
  });

  (review.vagueTerms || []).forEach((flag, idx) => {
    if (
      typeof flag.startIndex === "number" &&
      typeof flag.endIndex === "number" &&
      flag.startIndex >= 0 &&
      flag.endIndex <= text.length &&
      flag.startIndex < flag.endIndex
    ) {
      candidateSpans.push({
        key: `vague-${idx}`,
        start: flag.startIndex,
        end: flag.endIndex,
        kind: "vague",
        label: `Vague term: ${flag.term}`
      });
    }
  });

  candidateSpans.sort((a, b) => a.start - b.start || (a.end - a.start) - (b.end - b.start));

  const accepted = [];
  let cursor = 0;
  for (const span of candidateSpans) {
    if (span.start >= cursor) {
      accepted.push(span);
      cursor = span.end;
    }
  }

  let pos = 0;
  for (const span of accepted) {
    if (span.start > pos) {
      el.originalHighlightedBox.append(document.createTextNode(text.slice(pos, span.start)));
    }
    const mark = document.createElement("mark");
    mark.className = `hl-mark hl-mark--${span.kind}`;
    mark.dataset.spanKey = span.key;
    mark.dataset.start = String(span.start);
    mark.dataset.end = String(span.end);
    mark.title = span.label;
    mark.textContent = text.slice(span.start, span.end);
    el.originalHighlightedBox.append(mark);
    pos = span.end;
  }

  if (pos < text.length) {
    el.originalHighlightedBox.append(document.createTextNode(text.slice(pos)));
  }
}

function focusOriginalQuote(startIndex, endIndex) {
  const marks = el.originalHighlightedBox.querySelectorAll(".hl-mark");
  marks.forEach((m) => m.classList.remove("is-focused"));

  let target = null;
  for (const mark of marks) {
    const s = Number(mark.dataset.start);
    const e = Number(mark.dataset.end);
    if (s === startIndex && e === endIndex) {
      target = mark;
      break;
    }
    if (!target && startIndex >= s && startIndex < e) {
      target = mark;
    }
  }

  if (target) {
    target.classList.add("is-focused");
    target.scrollIntoView({ behavior: "smooth", block: "center" });
    setTimeout(() => target.classList.remove("is-focused"), 2400);
  }
}

function renderVagueTerms() {
  const flags = state.activeReview.vagueTerms || [];
  el.vagueTermsList.replaceChildren();
  if (!flags.length) {
    const li = document.createElement("li");
    li.className = "muted";
    li.textContent = "No flagged vague terms detected.";
    el.vagueTermsList.append(li);
    return;
  }

  flags.forEach((flag) => {
    const li = document.createElement("li");
    li.className = "vague-item vague-item--clickable";
    li.tabIndex = 0;
    li.addEventListener("click", () => focusOriginalQuote(flag.startIndex, flag.endIndex));
    li.addEventListener("keydown", (e) => {
      if (e.key === "Enter" || e.key === " ") {
        e.preventDefault();
        focusOriginalQuote(flag.startIndex, flag.endIndex);
      }
    });

    const head = document.createElement("div");
    head.className = "review-item-head";

    const title = document.createElement("span");
    title.className = "review-item-title";
    title.textContent = `Term: "${flag.term}"`;

    head.append(title, makeBadge("VAGUE", "badge--unclear"));

    const quote = document.createElement("div");
    quote.className = "quote-chip";
    quote.textContent = `"${flag.quote}"`;

    const why = document.createElement("p");
    why.className = "review-detail";
    why.textContent = flag.whyItMatters;

    li.append(head, quote, why);
    el.vagueTermsList.append(li);
  });
}

function renderReviewItems() {
  const allItems = state.activeReview.items || [];
  const filtered = state.activeFilter === "ALL"
    ? allItems
    : allItems.filter((item) => item.status === state.activeFilter);

  el.reviewItemsList.replaceChildren();
  if (!filtered.length) {
    const li = document.createElement("li");
    li.className = "muted";
    li.textContent = "No requirement items match this filter.";
    el.reviewItemsList.append(li);
    return;
  }

  filtered.forEach((item) => {
    const li = document.createElement("li");
    const hasQuote = item.sourceQuote != null && typeof item.startIndex === "number" && typeof item.endIndex === "number";
    li.className = hasQuote ? "review-item review-item--clickable" : "review-item";
    if (hasQuote) {
      li.tabIndex = 0;
      li.addEventListener("click", () => focusOriginalQuote(item.startIndex, item.endIndex));
      li.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          focusOriginalQuote(item.startIndex, item.endIndex);
        }
      });
    }

    const head = document.createElement("div");
    head.className = "review-item-head";

    const title = document.createElement("span");
    title.className = "review-item-title";
    title.textContent = item.label;

    const badgeClass = item.status === "CONFIRMED"
      ? "badge--confirmed"
      : item.status === "UNCLEAR"
        ? "badge--unclear"
        : "badge--missing";
    head.append(title, makeBadge(item.status, badgeClass));

    li.append(head);

    if (item.sourceQuote) {
      const quote = document.createElement("div");
      quote.className = "quote-chip";
      quote.textContent = `"${item.sourceQuote}"`;
      li.append(quote);
    }

    const detail = document.createElement("p");
    detail.className = "review-detail";
    detail.textContent = item.detail || "";
    li.append(detail);

    el.reviewItemsList.append(li);
  });
}

function renderBriefHistoryDropdown() {
  const history = state.briefHistory || [];
  el.briefHistorySelect.replaceChildren();
  if (!history.length) {
    el.briefHistorySelect.hidden = true;
    return;
  }
  el.briefHistorySelect.hidden = false;
  history.forEach((b) => {
    const opt = document.createElement("option");
    opt.value = String(b.version);
    opt.textContent = `v${b.version} (${b.editedByUser ? "User edited" : "Auto-generated"})`;
    if (state.activeReview?.brief && state.activeReview.brief.version === b.version) {
      opt.selected = true;
    }
    el.briefHistorySelect.append(opt);
  });
}

function renderBriefEditor() {
  const brief = state.activeReview.brief;
  if (!brief) return;

  const modeLabel = brief.editedByUser ? "Edited by user" : "Generated from confirmed facts";
  el.briefVersionMeta.textContent = `Version ${brief.version} · ${modeLabel}`;

  el.briefFieldsContainer.replaceChildren();
  (brief.fields || []).forEach((field) => {
    const row = document.createElement("div");
    const isTbc = field.status === "TO_BE_CONFIRMED" || field.value === "To be confirmed";
    row.className = isTbc ? "brief-field-row is-tbc" : "brief-field-row";

    const header = document.createElement("div");
    header.className = "brief-field-header";

    const label = document.createElement("label");
    const inputId = `brief-field-${field.key}`;
    label.htmlFor = inputId;
    label.textContent = field.label;

    const badge = makeBadge(
      isTbc ? "To be confirmed" : "Confirmed",
      isTbc ? "badge--tbc" : "badge--confirmed"
    );
    header.append(label, badge);

    const input = document.createElement("input");
    input.id = inputId;
    input.type = "text";
    input.value = field.value;
    input.dataset.fieldKey = field.key;
    input.dataset.fieldLabel = field.label;
    input.addEventListener("input", () => {
      const trimmed = input.value.trim();
      const stillTbc = trimmed === "" || trimmed === "To be confirmed";
      row.classList.toggle("is-tbc", stillTbc);
      badge.className = `badge ${stillTbc ? "badge--tbc" : "badge--confirmed"}`;
      badge.textContent = stillTbc ? "To be confirmed" : "Confirmed";
    });

    row.append(header, input);
    el.briefFieldsContainer.append(row);
  });

  el.briefMarkdownTextarea.value = brief.content || "";
}

function collectEditedBriefFields() {
  const inputs = el.briefFieldsContainer.querySelectorAll("input[data-field-key]");
  return Array.from(inputs).map((input) => {
    const val = input.value.trim() || "To be confirmed";
    return {
      key: input.dataset.fieldKey,
      label: input.dataset.fieldLabel,
      value: val,
      status: val === "To be confirmed" ? "TO_BE_CONFIRMED" : "CONFIRMED"
    };
  });
}

function composeMarkdownFromFields(projectName, fields, questions) {
  const lines = [`# Project Brief: ${projectName}`, ""];
  fields.forEach((f) => {
    lines.push(`## ${f.label}`, f.value, "");
  });
  lines.push("## Open questions");
  if (!questions.length) {
    lines.push("No open questions.");
  } else {
    questions.slice(0, 7).forEach((q, idx) => {
      lines.push(`${idx + 1}. ${q.text}`);
    });
  }
  return lines.join("\n").trim();
}

async function handleSaveBrief() {
  if (!state.activeReview?.projectId) return;
  hideError();
  const fields = collectEditedBriefFields();
  const content = el.briefMarkdownTextarea.value.trim()
    || composeMarkdownFromFields(el.activeProjectNameInput.value.trim() || state.activeReview.projectName, fields, state.activeReview.questions || []);

  el.saveBriefBtn.disabled = true;
  el.saveBriefBtn.textContent = "Saving…";
  try {
    const savedBrief = await api.updateBrief(state.activeReview.projectId, content, fields);
    state.activeReview.brief = savedBrief;
    await loadBriefHistory(state.activeReview.projectId);
    renderBriefHistoryDropdown();
    renderBriefEditor();
    el.briefVersionMeta.textContent = `Saved as version ${savedBrief.version}`;
    notifySuccess(`Saved brief version ${savedBrief.version}.`);
  } catch (err) {
    showError(err);
  } finally {
    el.saveBriefBtn.disabled = false;
    el.saveBriefBtn.textContent = "Save New Version";
  }
}

function renderDeliverables() {
  const items = state.activeReview.deliverables || [];
  const isSaved = Boolean(state.activeReview.projectId);
  el.deliverablesList.replaceChildren();

  if (!items.length) {
    const li = document.createElement("li");
    li.className = "muted";
    li.textContent = "No confirmed deliverables yet — see client questions.";
    el.deliverablesList.append(li);
    return;
  }

  items.forEach((item) => {
    const li = document.createElement("li");
    li.className = item.complete ? "deliverable-row is-complete" : "deliverable-row";

    const checkbox = document.createElement("input");
    checkbox.type = "checkbox";
    checkbox.checked = Boolean(item.complete);
    checkbox.disabled = !isSaved;
    checkbox.setAttribute("aria-label", `Mark deliverable complete: ${item.text}`);
    checkbox.addEventListener("change", async () => {
      if (!isSaved) return;
      try {
        const updated = await api.updateDeliverable(state.activeReview.projectId, item.id, {
          complete: checkbox.checked
        });
        item.complete = updated.complete;
        li.classList.toggle("is-complete", updated.complete);
        notifySuccess(updated.complete ? "Deliverable marked complete." : "Deliverable marked incomplete.");
      } catch (err) {
        checkbox.checked = !checkbox.checked;
        showError(err);
      }
    });

    const content = document.createElement("div");
    content.className = "deliverable-content";

    const textInput = document.createElement("input");
    textInput.type = "text";
    textInput.className = "deliverable-input";
    textInput.value = item.text;
    textInput.maxLength = 500;
    textInput.disabled = !isSaved;
    textInput.setAttribute("aria-label", "Edit deliverable text");
    textInput.addEventListener("change", async () => {
      const nextText = textInput.value.trim();
      if (!isSaved || !nextText || nextText === item.text) {
        textInput.value = item.text;
        return;
      }
      try {
        const updated = await api.updateDeliverable(state.activeReview.projectId, item.id, {
          text: nextText
        });
        item.text = updated.text;
        notifySuccess("Deliverable updated.");
      } catch (err) {
        textInput.value = item.text;
        showError(err);
      }
    });

    const meta = document.createElement("span");
    meta.className = "muted";
    meta.textContent = item.sourceQuote
      ? `Source: ${item.source} · Quote: "${item.sourceQuote}"`
      : `Source: ${item.source}`;

    content.append(textInput, meta);
    li.append(checkbox, content);
    el.deliverablesList.append(li);
  });
}

async function handleAddDeliverable(event) {
  event.preventDefault();
  if (!state.activeReview?.projectId) return;
  const text = el.newDeliverableInput.value.trim();
  if (!text) return;

  el.addDeliverableBtn.disabled = true;
  try {
    const created = await api.addDeliverable(state.activeReview.projectId, text);
    state.activeReview.deliverables.push(created);
    el.newDeliverableInput.value = "";
    renderDeliverables();
    notifySuccess("Deliverable added.");
  } catch (err) {
    showError(err);
  } finally {
    el.addDeliverableBtn.disabled = false;
  }
}

function renderQuestions() {
  const questions = state.activeReview.questions || [];
  const isSaved = Boolean(state.activeReview.projectId);
  el.questionsList.replaceChildren();

  if (!questions.length) {
    const li = document.createElement("li");
    li.className = "muted";
    li.textContent = "No client clarification questions needed.";
    el.questionsList.append(li);
    return;
  }

  questions.forEach((q) => {
    const li = document.createElement("li");
    li.className = "question-item";

    const head = document.createElement("div");
    head.className = "question-head";

    const priorityBadge = makeBadge(`Priority ${q.priority}`, "badge--priority");
    const statusBadge = makeBadge(
      q.status,
      q.status === "ANSWERED" ? "badge--confirmed" : "badge--unclear"
    );
    head.append(priorityBadge, statusBadge);

    const text = document.createElement("p");
    text.className = "question-text";
    text.textContent = q.text;

    li.append(head, text);

    if (isSaved) {
      const answerRow = document.createElement("div");
      answerRow.className = "question-answer-row";

      const answerInput = document.createElement("input");
      answerInput.type = "text";
      answerInput.placeholder = "Record client's answer…";
      answerInput.value = q.answer || "";
      answerInput.setAttribute("aria-label", `Answer for question: ${q.text}`);

      const saveAnsBtn = document.createElement("button");
      saveAnsBtn.type = "button";
      saveAnsBtn.className = "btn btn-secondary btn-sm";
      saveAnsBtn.textContent = "Save Answer";
      saveAnsBtn.addEventListener("click", async () => {
        try {
          const ans = answerInput.value.trim();
          const updated = await api.updateQuestion(state.activeReview.projectId, q.id, {
            answer: ans,
            status: ans ? "ANSWERED" : "OPEN"
          });
          q.answer = updated.answer;
          q.status = updated.status;
          renderQuestions();
          notifySuccess("Client answer saved.");
        } catch (err) {
          showError(err);
        }
      });

      answerRow.append(answerInput, saveAnsBtn);
      li.append(answerRow);
    }

    el.questionsList.append(li);
  });
}

async function handleSaveProjectMeta() {
  if (!state.activeReview?.projectId) return;
  const projectName = el.activeProjectNameInput.value.trim();
  const status = el.activeProjectStatusSelect.value;
  if (!projectName) {
    showError(new Error("Project name cannot be empty."));
    return;
  }
  try {
    const updated = await api.updateProject(state.activeReview.projectId, { projectName, status });
    state.activeReview.projectName = updated.projectName;
    state.activeReview.status = updated.status;
    await loadSavedProjects();
    notifySuccess("Project info updated.");
  } catch (err) {
    showError(err);
  }
}

async function handleReanalyze() {
  if (!state.activeReview?.projectId) return;
  hideError();
  el.reanalyzeBtn.disabled = true;
  el.reanalyzeBtn.textContent = "Re-analysing…";
  try {
    const refreshed = await api.reanalyzeProject(state.activeReview.projectId, state.showAllQuestions);
    state.activeReview = refreshed;
    await loadBriefHistory(refreshed.projectId);
    renderWorkspace();
    await loadSavedProjects();
    notifySuccess(`Re-analysed project; brief version ${refreshed.brief.version} created.`);
  } catch (err) {
    showError(err);
  } finally {
    el.reanalyzeBtn.disabled = false;
    el.reanalyzeBtn.textContent = "Re-analyse";
  }
}

async function handleDeleteActiveProject() {
  if (!state.activeReview?.projectId) return;
  await handleDeleteProjectById(state.activeReview.projectId, state.activeReview.projectName);
}

async function handleDeleteProjectById(projectId, projectName) {
  const confirmed = window.confirm(`Delete "${projectName}" and all of its brief versions, checklist items, and questions?`);
  if (!confirmed) return;

  try {
    await api.deleteProject(projectId);
    if (state.activeReview && state.activeReview.projectId === projectId) {
      state.activeReview = null;
      state.briefHistory = [];
      renderWorkspace();
    }
    await loadSavedProjects();
    notifySuccess(`Deleted project "${projectName}".`);
  } catch (err) {
    showError(err);
  }
}

async function handleCopyBrief() {
  if (!state.activeReview) return;
  const fields = collectEditedBriefFields();
  const name = el.activeProjectNameInput.value.trim() || state.activeReview.projectName;
  const text = el.briefMarkdownTextarea.value.trim()
    || composeMarkdownFromFields(name, fields, state.activeReview.questions || []);
  await copyTextToClipboard(text, "Copied brief to clipboard.");
}

async function handleCopyQuestions() {
  if (!state.activeReview) return;
  const questions = state.activeReview.questions || [];
  if (!questions.length) {
    notifySuccess("No questions to copy.");
    return;
  }
  const formatted = questions
    .map((q, idx) => `${idx + 1}. ${q.text}`)
    .join("\n");
  await copyTextToClipboard(formatted, "Copied client questions to clipboard.");
}

async function handleCopyAll() {
  if (!state.activeReview) return;
  try {
    let text;
    if (state.activeReview.projectId) {
      text = await api.exportProject(state.activeReview.projectId, "markdown");
    } else {
      const fields = collectEditedBriefFields();
      const markdown = el.briefMarkdownTextarea.value.trim()
        || composeMarkdownFromFields(state.activeReview.projectName, fields, state.activeReview.questions || []);
      const questions = (state.activeReview.questions || [])
        .map((q, idx) => `${idx + 1}. [P${q.priority}] ${q.text}`)
        .join("\n");
      text = `${markdown}\n\n## Client Clarification Questions\n${questions}`;
    }
    await copyTextToClipboard(text, "Copied brief and questions to clipboard.");
  } catch (err) {
    showError(err);
  }
}

async function copyTextToClipboard(text, successMessage) {
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(text);
    } else {
      fallbackCopy(text);
    }
    notifySuccess(successMessage);
  } catch {
    try {
      fallbackCopy(text);
      notifySuccess(successMessage);
    } catch {
      showError(new Error("Could not copy automatically. Please select and copy the text manually."));
    }
  }
}

function fallbackCopy(text) {
  const helper = document.createElement("textarea");
  helper.value = text;
  helper.setAttribute("readonly", "");
  helper.style.position = "fixed";
  helper.style.left = "-9999px";
  document.body.appendChild(helper);
  helper.select();
  const ok = document.execCommand("copy");
  document.body.removeChild(helper);
  if (!ok) {
    throw new Error("execCommand copy failed");
  }
}

/* -------------------- Sharing & exporting ------------------- */

async function handleDuplicateProject() {
  if (!state.activeReview?.projectId) return;
  const baseName = el.activeProjectNameInput.value.trim() || state.activeReview.projectName || "Project";
  try {
    const created = await api.createProject(`${baseName} (copy)`, state.activeReview.originalRequest);
    await loadSavedProjects();
    notifySuccess(`Duplicated as "${created.projectName}".`);
    await openProject(created.projectId);
  } catch (err) {
    if (err.status === 401) {
      handleAuthExpired();
      return;
    }
    showError(err);
  }
}

/** Copy a client-ready plain-text summary that can be pasted into email or chat. */
async function handleShareProject() {
  if (!state.activeReview) return;
  const name = el.activeProjectNameInput.value.trim() || state.activeReview.projectName || "Project";
  const fields = state.activeReview.projectId ? collectEditedBriefFields() : (state.activeReview.brief?.fields || []);
  const lines = [`Project brief — ${name}`, ""];
  fields.forEach((f) => {
    lines.push(`${f.label}: ${f.value}`);
  });
  const openQuestions = (state.activeReview.questions || []).filter((q) => q.status !== "ANSWERED");
  if (openQuestions.length) {
    lines.push("", "Open questions:");
    openQuestions.slice(0, 7).forEach((q, idx) => {
      lines.push(`${idx + 1}. ${q.text}`);
    });
  }
  lines.push("", "Prepared with BriefReady.");
  await copyTextToClipboard(lines.join("\n"), "Copied a shareable brief summary.");
}

/** Opens a clean print view; the browser's "Save as PDF" produces the file. */
function handleDownloadPdf() {
  const review = state.activeReview;
  if (!review) return;

  const name = el.activeProjectNameInput.value.trim() || review.projectName || "Project Brief";
  const fields = review.projectId ? collectEditedBriefFields() : (review.brief?.fields || []);
  const markdown = el.briefMarkdownTextarea.value.trim()
    || composeMarkdownFromFields(name, fields, review.questions || []);
  const questions = (review.questions || [])
    .map((q) => `[P${q.priority}] ${q.text}${q.answer ? ` — Answer: ${q.answer}` : ""}`)
    .join("\n");

  const bodyHtml = markdownToHtml(markdown);
  const questionsHtml = questions
    ? `<section class="print-questions"><h2>Client clarification questions</h2><pre>${escapeHtml(questions)}</pre></section>`
    : "";
  const date = new Date().toLocaleDateString(undefined, { year: "numeric", month: "long", day: "numeric" });

  const printWindow = window.open("", "_blank");
  if (!printWindow) {
    showError(new Error("Your browser blocked the print window. Please allow pop-ups and try again."));
    return;
  }

  printWindow.document.write(`<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>${escapeHtml(name)} — BriefReady</title>
<style>
  :root { color-scheme: light; }
  * { box-sizing: border-box; }
  body { margin: 0; padding: 48px; font-family: "Segoe UI", system-ui, -apple-system, sans-serif;
         color: #16202e; line-height: 1.6; }
  header { border-bottom: 3px solid #2f6df6; padding-bottom: 18px; margin-bottom: 28px; }
  .brand { font-size: 13px; font-weight: 700; letter-spacing: .14em; text-transform: uppercase; color: #2f6df6; }
  h1 { font-size: 28px; margin: 8px 0 6px; line-height: 1.25; }
  .meta { color: #5d6b7f; font-size: 13px; }
  h2 { font-size: 20px; margin: 28px 0 10px; color: #16202e; }
  h3 { font-size: 15px; margin: 18px 0 4px; text-transform: uppercase; letter-spacing: .06em; color: #2f6df6; }
  p { margin: 4px 0 10px; }
  pre { white-space: pre-wrap; font-family: inherit; margin: 0; }
  .print-questions { border-top: 1px solid #d8e0ee; margin-top: 32px; padding-top: 8px; }
  @page { margin: 18mm; }
  @media print { body { padding: 0; } }
</style>
</head>
<body>
  <header>
    <div class="brand">BriefReady</div>
    <h1>${escapeHtml(name)}</h1>
    <div class="meta">Generated ${escapeHtml(date)} · Readiness-focused project brief</div>
  </header>
  ${bodyHtml}
  ${questionsHtml}
</body>
</html>`);
  printWindow.document.close();
  printWindow.focus();
  setTimeout(() => printWindow.print(), 350);
  notifySuccess("Print view ready — choose “Save as PDF”.");
}

function markdownToHtml(markdown) {
  return markdown
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line.length > 0)
    .map((line) => {
      if (line.startsWith("### ")) return `<h3>${escapeHtml(line.slice(4))}</h3>`;
      if (line.startsWith("## ")) return `<h3>${escapeHtml(line.slice(3))}</h3>`;
      if (line.startsWith("# ")) return `<h2>${escapeHtml(line.slice(2))}</h2>`;
      return `<p>${escapeHtml(line)}</p>`;
    })
    .join("\n");
}

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

async function maybeOpenProjectFromUrl() {
  const params = new URLSearchParams(window.location.search);
  const raw = params.get("project");
  if (!raw || !/^\d+$/.test(raw)) return;
  const projectId = Number(raw);
  if (state.activeReview?.projectId === projectId) return;
  if (!state.allProjects.some((p) => p.id === projectId)) return;
  await openProject(projectId);
}
