# TASK-009C-FIX — native screenshot evidence

Native JavaFX Scene snapshots with shell/sidebar. HTTP fixture localhost only; not DEV, PostgreSQL TEST or Gemini. Outer Stage sizes are in filenames; actual Scene pixels exclude Windows decoration. Dialog PNGs capture their separate Scene.

## Quick review

[Two methods 1280](after/selection-methods-1280x800.png) · [Two methods 1024](after/selection-methods-1024x720.png) · [Quiz browser](after/selection-quizzes-1280x800.png) · [No default subject](after/selection-no-subject-1280x800.png) · [Selected questions 1920](after/selection-bank-selected-1920x1080.png) · [Selected panel at narrow scroll bottom](after/selection-bank-selected-bottom-1024x720.png) · [Chapter/difficulty retained](after/selection-bank-final-1280x800.png) · [Change subject — Cancel](after/selection-change-subject-cancel.png) · [Change subject — Confirm](after/selection-change-subject-confirm.png) · [Quiz preview](after/selection-quiz-preview.png) · [Selected preview](after/selection-bank-preview.png) · [Loading](after/selection-loading-1280x800.png) · [Read error](after/selection-error-1280x800.png)

## BEFORE — 12 images

| Image | PNG pixels | SHA-256 |
|---|---|---|
| [assignment-question-picker-1024x720.png](before/assignment-question-picker-1024x720.png) | 1008×681 | afdaafb56e0e27ac4a409138074a839422f1e429c3f4bf1390e1cac13e01f1ff |
| [assignment-question-picker-1280x800.png](before/assignment-question-picker-1280x800.png) | 1264×761 | f45cefdd920fef6ce5bd457be0c2030af506dc0a8bdd5b394e7accad3f0d82f2 |
| [assignment-question-picker-1920x1080.png](before/assignment-question-picker-1920x1080.png) | 1904×1041 | 2b006c2bbee8da700318d8fa395846473252fea3d65c0969fc15b87411be94e4 |
| [assignment-recipients-1024x720.png](before/assignment-recipients-1024x720.png) | 1008×681 | e753b37319f7597df9fb8e5f7c8cc7a9a9974d867ec9f0bea6176f9e8853814e |
| [assignment-recipients-1280x800.png](before/assignment-recipients-1280x800.png) | 1264×761 | 7907379eb5db80ab199babd6b38076ad6ae2d62cd2608cd09ccde55c81ebec37 |
| [assignment-recipients-1920x1080.png](before/assignment-recipients-1920x1080.png) | 1904×1041 | b30a05431edb3c05824b0bec280fc5dc55fbd28c8a1c6a0440bcf9ba1269f286 |
| [assignment-step1-picker-1024x720.png](before/assignment-step1-picker-1024x720.png) | 1008×681 | 8d73e218e9ead11b057d8a36fa75777ceff5ea2674481d67a9d118e9c9b24e96 |
| [assignment-step1-picker-1280x800.png](before/assignment-step1-picker-1280x800.png) | 1264×761 | 8b9e61728d027047643ee62547bf8e4490fa789dbc7296ae55284a5b6942d943 |
| [assignment-step1-picker-1920x1080.png](before/assignment-step1-picker-1920x1080.png) | 1904×1041 | a7d21b44e4c9220fc80162ab1995b8afc7288473019730e5e22f71f5c7024aae |
| [assignment-step1-quizzes-1024x720.png](before/assignment-step1-quizzes-1024x720.png) | 1008×681 | f022f48b9aaf976ca149075690a4308db3ab70898b74c47ee328813d0714959e |
| [assignment-step1-quizzes-1280x800.png](before/assignment-step1-quizzes-1280x800.png) | 1264×761 | 9b6f0d08ec6e4860de240fe1e9fcc106f26ed682408f007b8c0858c0a498d563 |
| [assignment-step1-quizzes-1920x1080.png](before/assignment-step1-quizzes-1920x1080.png) | 1904×1041 | 541821981f93d8943a7c9dae8bd9a370e910995960f2c2878f5702beb2d11b83 |

## AFTER — 28 images

| Image | PNG pixels | SHA-256 |
|---|---|---|
| [selection-bank-final-1024x720.png](after/selection-bank-final-1024x720.png) | 1008×681 | a827ee593ea3a26de38d14e03c16ba1b660e1aea24356b14fd1f8f743f18902e |
| [selection-bank-final-1280x800.png](after/selection-bank-final-1280x800.png) | 1264×761 | 300e9167c778442892ec0c91c2b0249337b461992538669acb2b6a1a0799a236 |
| [selection-bank-final-1920x1080.png](after/selection-bank-final-1920x1080.png) | 1904×1041 | f819375ffa1a256bb38838dd50eea75e1e4f5a833cdd1853f59c3f186fcaccec |
| [selection-bank-preview.png](after/selection-bank-preview.png) | 829×675 | e98dd774034a62ebc34cc64194ae2a509c5eae1d3ba656c78ed1ac9d84fb6b28 |
| [selection-bank-selected-1024x720.png](after/selection-bank-selected-1024x720.png) | 1008×681 | 487fd2c00a96ebd1fa169ae4df8bd5f9b0182acd6be2942a0979eac02af73047 |
| [selection-bank-selected-1280x800.png](after/selection-bank-selected-1280x800.png) | 1264×761 | 1ca54199248b5cf4c6492796629cb32efd83db78429a266d274e7bd5583a05d9 |
| [selection-bank-selected-1920x1080.png](after/selection-bank-selected-1920x1080.png) | 1904×1041 | 3874742206e32f97babec11ff1b8a9fc32134c9e04972a38f277c74f8e8b8cca |
| [selection-bank-selected-bottom-1024x720.png](after/selection-bank-selected-bottom-1024x720.png) | 1008×681 | 1cdad0e233e929495ccb1c0c8e2c354ab0bf2f88d3cf913a0f132c492275fd73 |
| [selection-bank-selected-bottom-1280x800.png](after/selection-bank-selected-bottom-1280x800.png) | 1264×761 | f7d8c2784f4f75702343830572f2a094da0e46d60106c7e43b41853171ebda39 |
| [selection-bank-selected-bottom-1920x1080.png](after/selection-bank-selected-bottom-1920x1080.png) | 1904×1041 | 5a0fa5a716463366f4ac30deb3405b364b5baf47e49b4e8166c1b488a05d246e |
| [selection-change-subject-cancel.png](after/selection-change-subject-cancel.png) | 422×161 | 991be0570ee16dd5e51969d2a20dd82e8f57b25b28be2318c99baf977ca3b29b |
| [selection-change-subject-confirm.png](after/selection-change-subject-confirm.png) | 422×161 | 991be0570ee16dd5e51969d2a20dd82e8f57b25b28be2318c99baf977ca3b29b |
| [selection-error-1024x720.png](after/selection-error-1024x720.png) | 1008×681 | 8a8364525e0b5f088ca46e06c4ba19e153751bdf11dbd29b0ef50c663e5c2e16 |
| [selection-error-1280x800.png](after/selection-error-1280x800.png) | 1264×761 | e30237eb584758b398375240fb53cd7eb042d529fd1561a032e1a35cf69f8237 |
| [selection-error-1920x1080.png](after/selection-error-1920x1080.png) | 1904×1041 | 94c4f4ec9384ea688f96ed44c851cd9c30472e389aa581e51dbcdfd651e54b78 |
| [selection-loading-1024x720.png](after/selection-loading-1024x720.png) | 1008×681 | f04d5fa205853806bc9acbaa89ab9f248a2227cb05ad064124a1b3fc1afa5f44 |
| [selection-loading-1280x800.png](after/selection-loading-1280x800.png) | 1264×761 | b9596ac2649cdcc1b0c172b83a6142f686eded37970baa63906ec4e7036a9332 |
| [selection-loading-1920x1080.png](after/selection-loading-1920x1080.png) | 1904×1041 | 7e91409d70647dcfedaeb4bf91141e2eb68cfd9ea8cb8f4fd75b6b8d6367d81d |
| [selection-methods-1024x720.png](after/selection-methods-1024x720.png) | 1008×681 | 42ceea4539a53d95590bf874af3dede3a23c7311fae3c39ee6e504459c2a2059 |
| [selection-methods-1280x800.png](after/selection-methods-1280x800.png) | 1264×761 | 44080774f703296cf8e312dfc061b6584ceab9b7968e4e3a8eb915add33673aa |
| [selection-methods-1920x1080.png](after/selection-methods-1920x1080.png) | 1904×1041 | 17dcf0c883ebbd73f6f4ee24b104e00c34dc4a31e8a436d9b654bab6dfe0ba59 |
| [selection-no-subject-1024x720.png](after/selection-no-subject-1024x720.png) | 1008×681 | 11303a8f47b525b91a4dd6340077c0d4dd8e549edc740a194795a3c7aeb5e9c1 |
| [selection-no-subject-1280x800.png](after/selection-no-subject-1280x800.png) | 1264×761 | 4ef3701cb0f5497c5fb2eeeb15e1c3fe888a0c6c3a0664769b657ae9b0a4907d |
| [selection-no-subject-1920x1080.png](after/selection-no-subject-1920x1080.png) | 1904×1041 | c8743e2c7af78fcaf15db7d40e21ca8ef5bb2eb9f83446bd423de336a3073d15 |
| [selection-quiz-preview.png](after/selection-quiz-preview.png) | 829×616 | 31ede640cfaa761ec7884bf957794ebe47f9f617a23561dfd1b0e202fd7e5a7f |
| [selection-quizzes-1024x720.png](after/selection-quizzes-1024x720.png) | 1008×681 | 44e1725378ac9b8bd80b347055e5dc41b6538beaaeeae632a56f44dc8afeed45 |
| [selection-quizzes-1280x800.png](after/selection-quizzes-1280x800.png) | 1264×761 | 168de5755913c14f532e52b309e05ade011c3e84bde1f568193956f2a2553433 |
| [selection-quizzes-1920x1080.png](after/selection-quizzes-1920x1080.png) | 1904×1041 | 2c47ca29b690d8b3113b132c49cd4a3fafdd0523e02c9b6f5da772a746b62a3f |

BEFORE files were copied before editing from the existing TASK009C after/ evidence; the original folder is intact. Other PNGs in the FIX after/ folder are regression captures from unchanged builder/assignment scenarios. They are not new visual approval evidence for those screens.
