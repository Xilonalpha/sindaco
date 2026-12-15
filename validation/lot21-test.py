from pathlib import Path
s=Path('app/src/main/java/com/example/data/repository/CivicCloudRepository.kt').read_text()
assert 'collection("users").document(uid).collection("citizen_reports")' not in s
assert 'collection.whereEqualTo("userId", uid)' in s
assert 'filterKeys { it in allowed }' in s
assert 'PhotoEvidence.uploadSanitized' in s
assert 'put("transitionReason", reasonClean.take(500))' not in s
print('5 static checks PASS')
