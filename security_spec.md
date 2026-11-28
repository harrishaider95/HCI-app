# ExamReady Security Specification

## 1. Data Invariants
1. **User & PII Isolation**: A `/users/{userId}` document contains PII (`email`). Only the owner (`request.auth.uid == userId`) or a verified Admin can read or update it.
2. **Self-Role Escalation Prevention**: Users cannot assign themselves `'admin'` or `'teacher'` roles on registration or profile update. Initial role on self-create is strictly `'student'` (or `'parent'`/`'teacher'` only if changed by Admin, or `'student'` default). Wait: to support Teacher/Parent demo viewing via explicit sharing, any authenticated user can act as a teacher/parent viewer ONLY for `/sharedAccess` records explicitly addressed to their verified `email` (`resource.data.viewerEmail == request.auth.token.email`), without needing elevated role privileges on `/users`.
3. **Subcollection Ownership**: All `/users/{userId}/subjects`, `topics`, `studyPlan`, `studySessions`, `quizAttempts`, `answerEvaluations`, `aiTutorSessions`, `pastPapers`, and `notifications` documents must have `ownerId == userId` and match `request.auth.uid == userId`.
4. **Community Answer Integrity**: A student creating a `/communityQuestions/{questionId}/answers/{answerId}` cannot label it `'Checked by Teacher'` or `'Checked by Moderator'`. Only a verified Admin or Teacher can update `verificationLabel` to checked states.
5. **Challenge Isolation**: Only `creatorId` or `opponentId` can read or list a `/challenges/{challengeId}` document. Once `status == 'completed'`, scores are terminal and cannot be modified by students.
6. **Teacher/Parent Read-Only Access**: `/sharedAccess/{shareId}` can only be created, modified, or deleted by `studentId == request.auth.uid`. Viewers (`viewerEmail == request.auth.token.email && active == true`) have strictly `get`/`list` read access.

## 2. The "Dirty Dozen" Attack Payloads (All Must Return PERMISSION_DENIED)
1. **Shadow Field Injection on User Create**: `{ uid: "u1", role: "admin", isAdmin: true, ... }` -> Rejected (`role` must be `'student'`, unknown keys blocked by `hasOnly`).
2. **Cross-User Subcollection Read**: User B attempts `get` on `/users/userA/quizAttempts/attempt1` -> Rejected (`request.auth.uid != userA`).
3. **PII Blanket Scrape**: User B attempts `list` on `/users` -> Rejected (`allow list: if isAdmin()`).
4. **ID Poisoning**: Creating `/users/u1/topics/<200-char-invalid-id!@#>` -> Rejected (`isValidId` regex + max 128 chars).
5. **Owner Spoofing**: User A creates `/users/u1/topics/t1` with `ownerId: "userB"` -> Rejected (`ownerId == request.auth.uid`).
6. **Self-Verifying Community Answer**: Student posts `/communityQuestions/q1/answers/a1` with `verificationLabel: "Checked by Teacher"` -> Rejected.
7. **Terminal Challenge Tampering**: Student attempts to update `creatorScore` on a challenge where `status == 'completed'` -> Rejected.
8. **Parent Mutating Student Share**: Parent attempts to update `shareScores: true` on `/sharedAccess/s1` -> Rejected (only `studentId == request.auth.uid` can update).
9. **Unverified Email Spoofing**: Request with `email: "harrishaider95@gmail.com"` and `email_verified: false` -> Rejected (`isVerified()` requires `email_verified == true`).
10. **Client-Provided Backdated Timestamp**: Creating a document with `createdAt: "2020-01-01T00:00:00Z"` instead of `serverTimestamp()` -> Rejected (`createdAt == request.time`).
11. **Friend Request Impersonation**: User C creates `/friendRequests/r1` with `fromUid: "userA"` -> Rejected (`fromUid == request.auth.uid`).
12. **Unbounded Array / Oversized Payload**: Topic `keyPoints` array > 30 items or `body` > 3000 chars -> Rejected.
