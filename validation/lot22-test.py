from pathlib import Path
r=Path('app/src/main/java/com/example/data/repository/CivicCloudRepository.kt').read_text()
p=Path('app/src/main/java/com/example/data/repository/PhotoEvidence.kt').read_text()
u=Path('app/src/main/java/com/example/ui/screens/RegistryDialogs.kt').read_text()
assert 'collection("water_turns")' in r and 'collection("water_rotations")' not in r
assert 'documentHash = originalHash.trim().lowercase()' in u
assert 'payloadForHash' not in u
assert 'require(hash == expectedHash)' in p
assert 'file.parentFile == root' in p
assert 'out.size() + n <= 5_000_000' in p
assert 'PhotoEvidence.uploadSanitized' in r
assert 'photoUri = photo?.first' in r
print('8 static checks PASS')
