// ========== Dark Mode ==========
document.addEventListener("DOMContentLoaded", () => {
  let body = document.body;
  let btn = document.getElementById("toggleBtn");

  if (localStorage.getItem("dark-mode") === "enabled") {
    body.classList.add("dark-mode");
    if (btn) btn.textContent = "☀️";
  } else {
    if (btn) btn.textContent = "🌙";
  }

  // Restore saved edits if any
  const savedEdits = JSON.parse(localStorage.getItem("page-edits") || "{}");
  const sections = document.querySelectorAll(
    "section p, section h3, .chips li, #contact address"
  );
  sections.forEach((sec, i) => {
    if (savedEdits["edit-" + i]) {
      sec.innerHTML = savedEdits["edit-" + i];
    }
  });

  // Restore saved images if any
  const savedImages = JSON.parse(localStorage.getItem("uploaded-images") || "{}");
  Object.keys(savedImages).forEach(id => {
    let img = document.getElementById(id);
    if (img) {
      img.src = savedImages[id];
    }
  });
});

// Dark mode toggle
function myFunction() {
  let body = document.body;
  let btn = document.getElementById("toggleBtn");

  body.classList.toggle("dark-mode");

  if (body.classList.contains("dark-mode")) {
    localStorage.setItem("dark-mode", "enabled");
    if (btn) btn.textContent = "☀️";
  } else {
    localStorage.setItem("dark-mode", "disabled");
    if (btn) btn.textContent = "🌙";
  }
}

// ========== Editable Text ==========
function toggleEdit() {
  const sections = document.querySelectorAll(
    "section p, section h3, .chips li, #contact address"
  );
  let btn = document.getElementById("editBtn");

  const isEditing = sections[0].isContentEditable;

  if (!isEditing) {
    // Turn editing ON
    sections.forEach(sec => {
      sec.contentEditable = "true";
      sec.style.outline = "1px dashed red";
    });
    btn.textContent = "💾 Save";
  } else {
    // Turn editing OFF and save changes
    const edits = {};
    sections.forEach((sec, i) => {
      sec.contentEditable = "false";
      sec.style.outline = "none";
      edits["edit-" + i] = sec.innerHTML;
    });
    localStorage.setItem("page-edits", JSON.stringify(edits));
    btn.textContent = "✏️ Edit";
  }
}

// ========== Image Upload ==========
document.addEventListener("DOMContentLoaded", () => {
  // --- DOM refs ---
  const form = document.getElementById("uploadForm");
  const photoInput = document.getElementById("photoInput");
  const fileLabelText = document.getElementById("fileLabelText");
  const filePreview = document.getElementById("filePreview");
  const previewImg = document.getElementById("previewImg");
  const previewName = document.getElementById("previewName");
  const imageTypeSelect = document.getElementById("imageType");

  const defaults = {
    profilephoto: "Photos/Pic.jpg",
    projecta: "Photos/Quiz.png",
    projectb: "Photos/Recipe.png",
    projectc: "Photos/Weather.png"
  };

  // Restore saved images or fallback to defaults
  const savedImages = JSON.parse(localStorage.getItem("portfolio-images") || "{}");
  Object.keys(defaults).forEach(key => {
    const el = document.getElementById(key);
    if (el) {
      el.src = savedImages[key] || defaults[key];
      // If image fails to load (e.g. uploaded file deleted), fall back and clean localStorage
      el.onerror = () => {
        el.src = defaults[key];
        const cur = JSON.parse(localStorage.getItem("portfolio-images") || "{}");
        if (cur[key]) { delete cur[key]; localStorage.setItem("portfolio-images", JSON.stringify(cur)); }
      };
    }
  });

  // When user picks a file
  photoInput.addEventListener("change", () => {
    const f = photoInput.files[0];
    if (!f) {
      fileLabelText.textContent = "";
      filePreview.style.display = "none";
      previewImg.src = "";
      previewName.textContent = "";
      return;
    }
    fileLabelText.textContent = f.name;
    previewName.textContent = f.name;

    const reader = new FileReader();
    reader.onload = (e) => {
      previewImg.src = e.target.result;
      filePreview.style.display = "flex";
    };
    reader.readAsDataURL(f);
  });

  // Upload handler (sends POST /uploads, expects JSON { imageType, fileUrl })
  form.addEventListener("submit", async (e) => {
    e.preventDefault();

    if (!photoInput.files.length) {
      alert("Please choose an image file first.");
      return;
    }

    const fd = new FormData();
    fd.append("photo", photoInput.files[0]);
    fd.append("imageType", imageTypeSelect.value);

    try {
      const res = await fetch("/uploads", { method: "POST", body: fd });
      if (!res.ok) throw new Error("Upload failed: " + res.statusText);
      const data = await res.json();

      // map server's imageType (profile/projecta/..) to actual image element IDs
      const map = {
        profile: "profilephoto",
        projecta: "projecta",
        projectb: "projectb",
        projectc: "projectc"
      };
      const targetId = map[data.imageType];
      const imgEl = document.getElementById(targetId);
      if (imgEl) {
        imgEl.src = data.fileUrl; // new image served from /uploads/filename
        // save to localStorage so it persists on reload
        const cur = JSON.parse(localStorage.getItem("portfolio-images") || "{}");
        cur[targetId] = data.fileUrl;
        localStorage.setItem("portfolio-images", JSON.stringify(cur));
      }

      // clear preview + input
      photoInput.value = "";
      fileLabelText.textContent = "";
      filePreview.style.display = "none";

      alert("Upload succeeded!");
    } catch (err) {
      console.error(err);
      alert("Upload failed — check console and server logs.");
    }
  });
});
