const fs = require("fs");

const file = "web/shell_login.js";
let js = fs.readFileSync(file, "utf8");
if (js.includes("[MU_GL_DIAG]")) throw new Error("GL diagnostics already exist; refusing duplicate insertion.");

const patches = [
  [
    /GLImmediate\.MAX_TEXTURES\s*=\s*Math\.min\(Module\['GL_MAX_TEXTURE_IMAGE_UNITS'\]\s*\|\|\s*GLctx\.getParameter\(GLctx\.MAX_TEXTURE_IMAGE_UNITS\),\s*28\);/g,
    `Module.printErr("[MU_GL_DIAG] getParameter BEFORE", !!GLctx, GLctx.MAX_TEXTURE_IMAGE_UNITS);
        var maxTextureUnits;
        try {
          maxTextureUnits = Module['GL_MAX_TEXTURE_IMAGE_UNITS'] || GLctx.getParameter(GLctx.MAX_TEXTURE_IMAGE_UNITS);
          Module.printErr("[MU_GL_DIAG] getParameter AFTER", maxTextureUnits);
          GLImmediate.MAX_TEXTURES = Math.min(maxTextureUnits, 28);
        } catch (e) {
          Module.printErr("[MU_GL_DIAG] getParameter ERROR", e && e.stack || String(e));
          throw e;
        }`
  ],
  [
    "assert(maxTexUnits > 0);",
    `Module.printErr("[MU_GL_DIAG] TexEnvJIT.init", maxTexUnits, !!gl, typeof GLctx !== "undefined" && !!GLctx, !!GL.currentContext);
            assert(maxTexUnits > 0);`
  ],
  [
    "s_texUnits.push(new CTexUnit());",
    `s_texUnits.push(new CTexUnit());
              if (i === maxTexUnits - 1) Module.printErr("[MU_GL_DIAG] TexEnvJIT.ready", s_texUnits.length);`
  ],
  [
    "err('WARNING: using emscripten GL immediate mode emulation. This is very limited in what it supports');",
    `Module.printErr("[MU_GL_DIAG] GLImmediate.init ENTER", ("Browser.useWebGL=" + Browser.useWebGL + " Module.useWebGL=" + Module.useWebGL + " hasGLctx=" + (typeof GLctx !== "undefined" && !!GLctx) + " currentContext=" + !!GL.currentContext));
        err('WARNING: using emscripten GL immediate mode emulation. This is very limited in what it supports');`
  ],
  [
    "GLImmediate.TexEnvJIT.init(GLctx, GLImmediate.MAX_TEXTURES);",
    `GLImmediate.TexEnvJIT.init(GLctx, GLImmediate.MAX_TEXTURES);
          Module.printErr("[MU_GL_DIAG] GLImmediate TexEnvJIT returned", GLImmediate.MAX_TEXTURES);`
  ],
  [
    "GLImmediate.clientColor = new Float32Array([1, 1, 1, 1]);",
    `GLImmediate.clientColor = new Float32Array([1, 1, 1, 1]);
          Module.printErr("[MU_GL_DIAG] GLImmediate.init COMPLETE", !!GLImmediate.matrixVersion, !!GLImmediate.rendererCache, !!GLImmediate.clientColor);`
  ]
];

for (const [oldText, newText] of patches) {
  const count = oldText instanceof RegExp ? (js.match(oldText) || []).length : js.split(oldText).length - 1;

  if (count !== 1) {
    if (oldText instanceof RegExp) {
      console.error("[MU_GL_DIAG] Candidate lines:");
      js.split("\n").forEach((line, i) => {
        if (/maxTextureUnits|MAX_TEXTURE_IMAGE_UNITS|getParameter/.test(line)) {
          console.error(`${i + 1}: ${line}`);
        }
      });
    }
    throw new Error(`Expected exactly 1 match, found ${count}: ${oldText}`);
  }

  js = js.replace(oldText, newText);
}

if ((js.match(/\[MU_GL_DIAG\]/g) || []).length !== 8) throw new Error("Expected exactly 8 GL diagnostics before writing.");
fs.writeFileSync(file, js);
console.log("MU_GL_DIAG_PATCH_OK: 5 diagnostics inserted");
