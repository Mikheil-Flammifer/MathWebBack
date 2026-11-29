# Problem catalog API

This repository provides the backend for a separate problem catalog. An authenticated user can call `GET /api/problems` with optional parameters:

- `categoryIds`: repeat this parameter to filter by multiple categories or subcategories, for example `categoryIds=2&categoryIds=3`. A problem must match **every** selected ID. A main-category selection matches the main category itself or any of its subcategories. The legacy single `categoryId` parameter is still supported; when both are supplied it is included among the required selections. Up to 50 categories may be selected.
- `difficulty`: one of the existing `DifficultyLevel` values, for example `LEVEL_2_ELEMENTARY`.
- `problemType`: `MULTIPLE_CHOICE`, `OPEN_ANSWER`, or `NUMERIC`.
- `source`: `all` (the default), `standalone`, or `quest`.
- `progress`: `all` (the default), `completed`, or `unfinished`, for the current user. A problem with a revealed solution counts as completed, and locked problems can appear as unfinished.
- `sortBy`: `difficulty` (the default), `category`, or `created`. Category sorting uses the primary category, the first ID supplied when tagging a problem.
- `descending`: `true` or `false` (default `false`).
- `page` and `size`: zero-based pagination; size is 1–100.

The response uses the existing `PageResponse` wrapper. Each problem has a `categories` array with the selected category and subcategory IDs and their `parentId`. The legacy single-category fields remain available and represent the primary category. `GET /api/categories` provides the category tree.

Teachers and administrators can create a problem using the existing `POST /api/problems`. Supply `categoryIds` as an array of up to 50 distinct category or subcategory IDs. `categoryId` still works for existing clients. To create a standalone problem, omit `questId`. A standalone problem is available to authenticated students immediately; it can be submitted through the existing `POST /api/problems/submit`, but it does not grant quest XP or quest completion.

`PUT /api/problems/{id}` accepts `categoryIds` to replace the full category list. Send an empty list to remove all categories. If the field is omitted, the existing categories are preserved unless the legacy `categoryId` is supplied. Existing primary-category progress statistics continue to use the primary category.

Students can browse standalone problems and published quest problems. Quest map locks remain in force: locked problems appear as limited entries with `locked: true` and omit their question and answer details. Draft quest problems are visible only to teachers and administrators. The existing problem detail and answer endpoints enforce the same quest locks.

The companion frontend provides the problem library at `/problems`, with category and difficulty filters and controls to create or edit problems. Its homework editor can also select questions from the library.
