# Student homework API

This backend provides individual homework assignments using existing problems. All endpoints require authentication and use the existing cookie/CSRF rules. Times are ISO 8601 UTC instants, for example `2026-12-20T18:00:00Z`.

## Connect a teacher and student

1. A teacher or admin sends `POST /api/homework/invitations` with `{"studentId": 42}`. The student must be active and have a verified account. The teacher needs the student's account ID; this API does not provide a student directory.
2. The student views pending invitations with `GET /api/homework/connections` and accepts using `POST /api/homework/invitations/{connectionId}/accept`.
3. Either party may remove the connection using `DELETE /api/homework/connections/{connectionId}`. Removing it stops new assignments; previously assigned work remains accessible to its teacher and student.

Both teachers and students can list their own connections with `GET /api/homework/connections?page=0&size=20`.

## Assign and complete homework

The teacher uses existing problem IDs to create one assignment for one connected student:

```http
POST /api/homework
Content-Type: application/json

{
  "studentId": 42,
  "title": "Fractions practice",
  "instructions": "Answer all questions.",
  "dueAt": "2026-12-20T18:00:00Z",
  "problemIds": [10, 11]
}
```

`dueAt` and `instructions` are optional. Assignments contain 1–50 distinct problems. Homework stores its own question text, options and answer key when assigned, independently of later edits to the original problem. Image paths are references to the existing uploaded files; deleting an original image can make it unavailable in homework.

Teachers and students use `GET /api/homework` to list their own assignments and `GET /api/homework/{id}` to read one. Responses contain only questions and options, not the answer key. Only the assigned student and assigning teacher can read an assignment.

The student submits all answers together exactly once:

```http
POST /api/homework/{id}/submit
Content-Type: application/json

{
  "answers": [
    {"problemId": 10, "selectedOptionId": 123},
    {"problemId": 11, "text": "1/2"}
  ]
}
```

Use `selectedOptionId` for multiple-choice questions and `text` for numeric or open-answer questions. The response gives the number correct and correctness per question. All questions have equal weight. Late submissions are accepted and marked late; `late` also indicates an overdue assignment that has not yet been submitted. Homework results are separate from ordinary quest progress and XP.

After submission the assigning teacher can add or replace a written comment with `PUT /api/homework/{id}/feedback` and `{"text":"Well done"}`. This first version automatically scores objective questions; feedback does not change the score. Students receive in-app notifications for invitations, assignments and feedback; teachers receive one on submission.

The repository contains the backend only. A frontend still needs screens for these endpoints and needs to route the notification links.
