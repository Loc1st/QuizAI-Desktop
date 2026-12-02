# TASK-009C — native screenshot evidence

HTTP fixture localhost only. BEFORE preserves prior checkpoint captures; AFTER is native JavaFX Scene snapshot with shell/sidebar, not a mockup. Filename sizes refer to outer Stage; the actual PNG is Scene size (Windows decorations excluded). See IMPLEMENTATION_RESULTS.md for content-area dimensions and test limits.

## Review shortcuts

[Empty 1280×800](after/assignment-list-1280x800.png) · [Many assignments 1024×720](after/assignment-many-1024x720.png) · [Choose quiz 1280×800](after/assignment-step1-quizzes-1280x800.png) · [Question picker 1280×800](after/assignment-question-picker-1280x800.png) · [Setup 1920×1080](after/assignment-step2-settings-1920x1080.png) · [Recipients](after/assignment-recipients-1280x800.png) · [Full review](after/authoring-assignment-chosen-1920x1080.png) · [Confirm](after/assignment-confirm.png) · [Published](after/authoring-assignment-published-1280x800.png) · [Loading](after/assignment-loading-1024x720.png) · [Error](after/assignment-error-1280x800.png) · [No results](after/assignment-no-result-1280x800.png)

## BEFORE — 6 images

| Native capture | PNG pixels | SHA-256 |
|---|---|---|
| [authoring-assignment-chosen-1024x720.png](before/authoring-assignment-chosen-1024x720.png) | 1008×681 | 82db11816a6eeea6f9173065c1cb6adfe31f1bd7397e1fab7125aa247ade144e |
| [authoring-assignment-chosen-1280x800.png](before/authoring-assignment-chosen-1280x800.png) | 1264×761 | a49be303a28b7c956a064b885f2947066368209e17232bf8eca8cfb8d41378b4 |
| [authoring-assignment-chosen-1920x1080.png](before/authoring-assignment-chosen-1920x1080.png) | 1904×1041 | c006192f43f8948d5d544b230c2628f010e69d1964fdda95206a5846692a1b4a |
| [authoring-assignment-published-1024x720.png](before/authoring-assignment-published-1024x720.png) | 1008×681 | 664c47ea891562eca522ea53525239dedba9d8bd7dc0922dae9986fd101276f4 |
| [authoring-assignment-published-1280x800.png](before/authoring-assignment-published-1280x800.png) | 1264×761 | 78b7c8c153b096b4605fb9f1d8ede7e9bc70931ea8dd4e11157c4c87e25db296 |
| [authoring-assignment-published-1920x1080.png](before/authoring-assignment-published-1920x1080.png) | 1904×1041 | 7b27a72b841e3e5d055c446bba366acfe22aa54b477b0e200e1280b4c85b1121 |

## AFTER — 37 images

| Native capture | PNG pixels | SHA-256 |
|---|---|---|
| [assignment-confirm.png](after/assignment-confirm.png) | 360×189 | 744eb1692227269b27891491e3d8e0f93ca855a0a4e96e3ee97c74105eb87453 |
| [assignment-error-1024x720.png](after/assignment-error-1024x720.png) | 1008×681 | 302c783a5815fef7e9277db801f437517ba7853ed26fa642c1ac4fe9a89720c6 |
| [assignment-error-1280x800.png](after/assignment-error-1280x800.png) | 1264×761 | 2e381633f4019a28079f19349d57fc1f1f1a66790278b93dd2f188100cc16df6 |
| [assignment-error-1920x1080.png](after/assignment-error-1920x1080.png) | 1904×1041 | 28d9c8e717bfedd138a16c3138412c4416dcf8e5f406edfafc1d7b80fa894fcb |
| [assignment-list-1024x720.png](after/assignment-list-1024x720.png) | 1008×681 | 856a0d24349a8a33dc774d343b49090dd29348cbdc280089edad43bf76042138 |
| [assignment-list-1280x800.png](after/assignment-list-1280x800.png) | 1264×761 | a8a02a69c1c487a1025dd85f82c7d8525afc4d5111399ee25e05fca13900d36a |
| [assignment-list-1920x1080.png](after/assignment-list-1920x1080.png) | 1904×1041 | dff97ef466ff9415c1ecb72d6987aeb365753a5a7fedea776e19c737d4ad3420 |
| [assignment-loading-1024x720.png](after/assignment-loading-1024x720.png) | 1008×681 | e06d6a2a85d2d73760600fbbd56d8ba5878bfa914b737eea6121d262718076bd |
| [assignment-loading-1280x800.png](after/assignment-loading-1280x800.png) | 1264×761 | f995ffa91296c8bdac08f261fb7744ad512cca464174714eeb76c90e91b1975b |
| [assignment-loading-1920x1080.png](after/assignment-loading-1920x1080.png) | 1904×1041 | 6a08de2fcd5a4789b9d43958c1794c9e55f8cad3350efd03d0d01ddd4d53523b |
| [assignment-many-1024x720.png](after/assignment-many-1024x720.png) | 1008×681 | a8a511868ad2eb22b19d91e73d5d28471cf8d97649bc8bb89920d9cf27888e43 |
| [assignment-many-1280x800.png](after/assignment-many-1280x800.png) | 1264×761 | da3c8ed3e2e516107e8a40c2733bf0acaec820c371c389889fb58b702bf9f72b |
| [assignment-many-1920x1080.png](after/assignment-many-1920x1080.png) | 1904×1041 | 9bff7d801b1d8981817dbdcb25608b908f9876e10f4a55facfe70e66f2dc60f2 |
| [assignment-no-result-1024x720.png](after/assignment-no-result-1024x720.png) | 1008×681 | 9fa7131cf94dc88eb2da11987165c6172919c29817fa185c691dd3862dfb7182 |
| [assignment-no-result-1280x800.png](after/assignment-no-result-1280x800.png) | 1264×761 | d018d4ceb8dbb6a7e362900e4742929ddb8b90442cb4df66ed94ea9a0906887d |
| [assignment-no-result-1920x1080.png](after/assignment-no-result-1920x1080.png) | 1904×1041 | 4b713d45c4df2ecedffaaf3ffb5b0d2c4fcc4d59309a71817a340b41a4d6ba8d |
| [assignment-question-picker-1024x720.png](after/assignment-question-picker-1024x720.png) | 1008×681 | afdaafb56e0e27ac4a409138074a839422f1e429c3f4bf1390e1cac13e01f1ff |
| [assignment-question-picker-1280x800.png](after/assignment-question-picker-1280x800.png) | 1264×761 | f45cefdd920fef6ce5bd457be0c2030af506dc0a8bdd5b394e7accad3f0d82f2 |
| [assignment-question-picker-1920x1080.png](after/assignment-question-picker-1920x1080.png) | 1904×1041 | 2b006c2bbee8da700318d8fa395846473252fea3d65c0969fc15b87411be94e4 |
| [assignment-recipients-1024x720.png](after/assignment-recipients-1024x720.png) | 1008×681 | e753b37319f7597df9fb8e5f7c8cc7a9a9974d867ec9f0bea6176f9e8853814e |
| [assignment-recipients-1280x800.png](after/assignment-recipients-1280x800.png) | 1264×761 | 7907379eb5db80ab199babd6b38076ad6ae2d62cd2608cd09ccde55c81ebec37 |
| [assignment-recipients-1920x1080.png](after/assignment-recipients-1920x1080.png) | 1904×1041 | b30a05431edb3c05824b0bec280fc5dc55fbd28c8a1c6a0440bcf9ba1269f286 |
| [assignment-step1-picker-1024x720.png](after/assignment-step1-picker-1024x720.png) | 1008×681 | 8d73e218e9ead11b057d8a36fa75777ceff5ea2674481d67a9d118e9c9b24e96 |
| [assignment-step1-picker-1280x800.png](after/assignment-step1-picker-1280x800.png) | 1264×761 | 8b9e61728d027047643ee62547bf8e4490fa789dbc7296ae55284a5b6942d943 |
| [assignment-step1-picker-1920x1080.png](after/assignment-step1-picker-1920x1080.png) | 1904×1041 | a7d21b44e4c9220fc80162ab1995b8afc7288473019730e5e22f71f5c7024aae |
| [assignment-step1-quizzes-1024x720.png](after/assignment-step1-quizzes-1024x720.png) | 1008×681 | f022f48b9aaf976ca149075690a4308db3ab70898b74c47ee328813d0714959e |
| [assignment-step1-quizzes-1280x800.png](after/assignment-step1-quizzes-1280x800.png) | 1264×761 | 9b6f0d08ec6e4860de240fe1e9fcc106f26ed682408f007b8c0858c0a498d563 |
| [assignment-step1-quizzes-1920x1080.png](after/assignment-step1-quizzes-1920x1080.png) | 1904×1041 | 541821981f93d8943a7c9dae8bd9a370e910995960f2c2878f5702beb2d11b83 |
| [assignment-step2-settings-1024x720.png](after/assignment-step2-settings-1024x720.png) | 1008×681 | c994b791a31aad1c1ffeb9a835609b190ce3217fe42ffbf75ec88c17f2f3918c |
| [assignment-step2-settings-1280x800.png](after/assignment-step2-settings-1280x800.png) | 1264×761 | 785b06559068ee4d67b3fcfbe06454b9c02f565b988b96296e266f5773b26f87 |
| [assignment-step2-settings-1920x1080.png](after/assignment-step2-settings-1920x1080.png) | 1904×1041 | 3c2d896b4156166708fff56ebe247d16cb821ee1270ae71e32a5abe9ab3c2c86 |
| [authoring-assignment-chosen-1024x720.png](after/authoring-assignment-chosen-1024x720.png) | 1008×681 | 0ef2723d818f947ed55e3a0bdb03ee27ee130b7a231f19601a47565dbbf8a45d |
| [authoring-assignment-chosen-1280x800.png](after/authoring-assignment-chosen-1280x800.png) | 1264×761 | 8a5aced5adc291f74cd19ceab3d1fcf3d23badaaa439bbe7105ae2b39c1af474 |
| [authoring-assignment-chosen-1920x1080.png](after/authoring-assignment-chosen-1920x1080.png) | 1904×1041 | da604755d5d0ffe9dbda034ae52d2a69eaa1d7f84a7989a03751eb7b4a9d62f3 |
| [authoring-assignment-published-1024x720.png](after/authoring-assignment-published-1024x720.png) | 1008×681 | 229d29d4c637e09f6c10225417870342243e4245991b1b8a49f564867cf8c3c3 |
| [authoring-assignment-published-1280x800.png](after/authoring-assignment-published-1280x800.png) | 1264×761 | b4850c5ec833a0eb4eb1f5d35fb0d89e48c4e3693eea16245634e04109999361 |
| [authoring-assignment-published-1920x1080.png](after/authoring-assignment-published-1920x1080.png) | 1904×1041 | 60066a2f0320f6ac7dd9f139c10dc54fbc9c55a241929d31dc053e24273af331 |

Other PNGs in AFTER are output from the unchanged builder regression scenarios executed by the same workflow test. They are not additional TASK-009B design changes or owner approval evidence.
