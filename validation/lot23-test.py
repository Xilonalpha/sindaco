from pathlib import Path
r=Path('firestore.rules').read_text().split('match /municipalities/{municipalityId}/water_turns/')[1].split('match /municipalities/')[0]
k=Path('app/src/main/java/com/example/data/repository/CivicCloudRepository.kt').read_text()
w=Path('mayor-web/center.js').read_text()
for field in ('scheduledWindowText','sourceClass','scheduleStatus','sourcePage'):
    assert f"'{field}'" in r and f'"{field}" to' in k and f'getString("{field}")' in k
assert 'canWriteMunicipal()' in r and 'allow update, delete: if false' in r
assert 'Turni idrici registrati' in w and 'non prova di erogazione' in w
print('6/6 static checks PASS')
