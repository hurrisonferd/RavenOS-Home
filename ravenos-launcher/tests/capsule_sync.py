"""F/I local candidate: explicit static capsule and narrow Chat Sync cursor projection.
Not a canonical serializer, grant issuer, durable cursor writer or network transport.
"""
import hashlib, json, re
from pathlib import Path
REV='34da1fe2c1ce9e40ea921f8ec20c42a00aeb2fd7'
PINS={
 'member':'d9304c80a4fe4f0540da04bc53c8bb1b0eec8541',
 'card':'886eb9ba09ea674467c61cf49679a1afb1cb4fb4',
 'role':'3738b42149eede9e0a106db5c80178ee34d2881b',
 'owner':'93b936d6c500eff1874e2e1d809397caff6c153b'}
SOURCE_PATHS={'member':'RavenOS/SystemsOS/Core/MemberOS/Members/KYU.json','card':'RavenOS/SystemsOS/Core/ElfOS/Profiles/Members/KYU.json','role':'RavenOS/SystemsOS/Core/ElfOS/Profiles/RICH-EMPLOYEE-DOSSIERS.v1.json','owner':'RavenOS/SystemsOS/Core/KyuOS/CURRENT.json'}
ROLE_FIELDS=('title','role','core_question','attention','action_signature','stopping_rule')
def encode(obj):
    return json.dumps(obj,ensure_ascii=False,sort_keys=True,separators=(',',':'),allow_nan=False).encode('utf-8')
def digest(obj): return hashlib.sha256(encode(obj)).hexdigest()
def capsule(member,card,role,owner):
    if (member['canonical_member'],card['name'],member['member_class'],owner['owner'],owner['authority']) != ('KYU','KYU','CORE_DIGI_FAE','KyuOS','RAVEN'):
        raise ValueError('owner/identity mismatch')
    if member['private_memory_access_granted'] is not False or card['sign']!='💗': raise ValueError('containment mismatch')
    selected={k:role[k] for k in ROLE_FIELDS}
    for k,v in selected.items():
        if k in ('attention','action_signature'):
            if not isinstance(v,list) or not all(type(x) is str for x in v): raise ValueError('role field type')
        elif type(v) is not str: raise ValueError('role field type')
    return {'schema':'ravenos.live.static-role-candidate.v1','member':'KYU','symbol':card['sign'],'membership_class':'MACHINE_ELF','native_class':member['member_class'],'owner':owner['owner'],'authority':owner['authority'],'source_revision':REV,'source_blobs':dict(PINS),'role':selected}
def git_blob_sha(data):
    return hashlib.sha1(b'blob '+str(len(data)).encode('ascii')+b'\x00'+data).hexdigest()
def capsule_from_pinned_bytes(raw):
    """Input bytes must be independently retrieved at REV from the trusted repository.
    Blob integrity is not authentication; no private sources are required.
    """
    if set(raw)!=set(PINS): raise ValueError('source set mismatch')
    for k,data in raw.items():
        if git_blob_sha(data)!=PINS[k]: raise ValueError('blob mismatch: '+k)
    parsed={k:json.loads(data) for k,data in raw.items()}
    parsed['role']=parsed['role']['members']['KYU']
    return capsule(**parsed)
HEX40=re.compile('[0-9a-f]{40}')
HEX64=re.compile('[0-9a-f]{64}')
# Existing Chat Sync contract exposes a settled cursor; verify its trust at the caller.
# The expected values must be supplied by an independently authenticated owner read.
def sync_projection(cursor, *, trusted_head, trusted_digest, grant_allows_metadata=False):
    if grant_allows_metadata is not True: raise PermissionError('metadata scope missing')
    if not isinstance(trusted_head,str) or not HEX40.fullmatch(trusted_head) or not isinstance(trusted_digest,str) or not HEX64.fullmatch(trusted_digest): raise ValueError('trusted coordinates missing')
    if cursor.get('settled_head')!=trusted_head or cursor.get('sync_digest')!=trusted_digest: raise ValueError('cursor mismatch')
    # No subject, free text, raw event, transcript, private memory, session token, or action.
    return {'settled_head':trusted_head,'sync_digest':trusted_digest}
# Read adapter for the existing owner-native durable cursor format. It never writes
# a cursor or authorizes a grant. The host must obtain the blob, expected work head,
# and ancestry proof independently through an authenticated owner route.
def verified_cursor_projection(raw, *, trusted_blob, required_work_head,
                               ancestry_verified=False, grant_allows_metadata=False):
    if grant_allows_metadata is not True:
        raise PermissionError('metadata scope missing')
    if ancestry_verified is not True:
        raise ValueError('settled ancestry unverified')
    if not isinstance(required_work_head,str) or not HEX40.fullmatch(required_work_head):
        raise ValueError('required work head missing')
    if not isinstance(raw,bytes) or len(raw)>65536 or not isinstance(trusted_blob,str) or not HEX40.fullmatch(trusted_blob) or git_blob_sha(raw)!=trusted_blob:
        raise ValueError('trusted cursor blob mismatch')
    def unique(pairs):
        out={}
        for k,v in pairs:
            if k in out: raise ValueError('duplicate cursor key')
            out[k]=v
        return out
    doc=json.loads(raw,object_pairs_hook=unique)
    if not isinstance(doc,dict) or doc.get('schema')!='ravenos.chat-sync.durable-current.v1' or doc.get('authority')!='RAVEN' or doc.get('owner')!='RavenOS temporal composition':
        raise ValueError('cursor owner mismatch')
    cursor=doc.get('payload')
    if not isinstance(cursor,dict) or doc.get('payload_sha256')!=digest(cursor) or doc.get('document_sha256')!=digest({k:v for k,v in doc.items() if k!='document_sha256'}):
        raise ValueError('cursor digest mismatch')
    flags=('transcript_content_included','private_content_included','chain_of_thought_included','owner_authority_granted','owner_effect_executed')
    if any(cursor.get(k) is not False for k in flags) or doc.get('automatic_carrier_adoption') is not False or doc.get('effect_authority') is not False:
        raise ValueError('cursor containment mismatch')
    if cursor.get('settled_head')!=required_work_head:
        raise ValueError('stale or wrong work coordinate')
    return sync_projection(cursor,trusted_head=required_work_head,trusted_digest=cursor.get('sync_digest'),grant_allows_metadata=True)
if __name__=='__main__':
    inputs=json.loads(Path(__file__).with_name('static-role-fixture.json').read_text())
    c=capsule(**inputs)
    print(encode(c).decode());print('candidate_context_hash='+digest(c))
