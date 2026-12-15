"""Authorized server-side FCM delivery, generic payloads only. Dry run by default."""
import argparse
ROLES={'SINDACO','ASSESSORE','DIRIGENTE','TECNICO_COMUNALE','PROTEZIONE_CIVILE','OPERATORE','AMMINISTRATORE'}
def eligible(claims):
    return claims.get('municipalityCode')=='084011' and claims.get('municipalRole') in ROLES

def main():
    p=argparse.ArgumentParser();p.add_argument('--project',required=True);p.add_argument('--database',required=True);p.add_argument('--apply',action='store_true');a=p.parse_args()
    if not a.apply:
        print('Dry run: no credentials accessed or messages sent');return
    import firebase_admin
    from firebase_admin import auth,messaging,firestore
    firebase_admin.initialize_app(options={'projectId':a.project})
    db=firestore.client(database_id=a.database)
    for row in db.collection('municipalities/084011/push_subscriptions').stream():
        data=row.to_dict();uid=row.id
        try: user=auth.get_user(uid)
        except auth.UserNotFoundError: continue
        if user.disabled or not eligible(user.custom_claims or {}):continue
        token=data.get('token')
        if not isinstance(token,str) or not 20<=len(token)<=4096:continue
        try: messaging.send(messaging.Message(token=token,notification=messaging.Notification(title='XILON CIVITAS',body='Consulta il registro municipale per gli aggiornamenti.')))
        except messaging.UnregisteredError: print('Subscription expired; renew from device')
if __name__=='__main__':main()
