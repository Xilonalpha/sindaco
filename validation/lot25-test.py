from pathlib import Path
r=Path('app/src/main/java/com/example/data/repository/CivicCloudRepository.kt').read_text()
p=Path('app/src/main/java/com/example/data/repository/PhotoEvidence.kt').read_text()
assert '.document(reportKey)' in r
assert 'sha256("$uid|$contentHash|' in r
assert 'Source.SERVER' in r
assert 'existing.getString("photoMetadataHash") == photo?.second' in r
assert 'ref.getBytes(5_000_000L)' in p
assert 'sha256Bytes(existing) == hash' in p
assert 'allow list, update, delete: if false' in Path('storage.rules').read_text()
print('7 static checks PASS')
