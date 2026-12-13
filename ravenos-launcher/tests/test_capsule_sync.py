import copy,json,unittest
from pathlib import Path
from capsule_sync import *
class Tests(unittest.TestCase):
 def setUp(self): self.data=json.loads(Path(__file__).with_name('static-role-fixture.json').read_text()); self.c=capsule(**self.data)
 def test_determinism(self): self.assertEqual(digest(self.c),digest(dict(reversed(list(self.c.items())))))
 def test_containment(self):
  d=copy.deepcopy(self.data)
  for field in ('relationships','voice','private_continuity','growth','journal','prosody','session','consent_id'): d['role'][field]='WITHHELD'
  self.assertEqual(self.c,capsule(**d))
 def test_identity(self):
  self.data['member']['canonical_member']='SYLPH'
  with self.assertRaises(ValueError): capsule(**self.data)
 def test_private(self):
  self.data['member']['private_memory_access_granted']=True
  with self.assertRaises(ValueError): capsule(**self.data)
 def test_tamper(self):
  self.data['role']['role']='changed'; self.assertNotEqual(digest(self.c),digest(capsule(**self.data)))
 def test_missing(self):
  del self.data['role']['role']
  with self.assertRaises(KeyError): capsule(**self.data)
 def test_git_blob(self): self.assertEqual(git_blob_sha(b''),'e69de29bb2d1d6434b8b29ae775ad8c2e48c5391')
 def test_blob_mismatch(self):
  with self.assertRaisesRegex(ValueError,'blob mismatch'): capsule_from_pinned_bytes({k:b'wrong' for k in PINS})
 def test_sync_scope(self):
  with self.assertRaises(PermissionError): sync_projection({},trusted_head=REV,trusted_digest='a'*64)
 def test_sync_projection(self):
  x={'settled_head':REV,'sync_digest':'a'*64,'private':'secret','subject':'private conversation','raw_frame':'secret'}
  self.assertEqual(sync_projection(x,trusted_head=REV,trusted_digest='a'*64,grant_allows_metadata=True),{'settled_head':REV,'sync_digest':'a'*64})
 def test_sync_mismatch(self):
  with self.assertRaises(ValueError): sync_projection({'settled_head':REV,'sync_digest':'b'*64},trusted_head=REV,trusted_digest='a'*64,grant_allows_metadata=True)
 def test_sync_missing_trust(self):
  with self.assertRaises(ValueError): sync_projection({},trusted_head='',trusted_digest='',grant_allows_metadata=True)
class DurableCursorTests(unittest.TestCase):
 def setUp(self):
  self.p={'settled_head':REV,'sync_digest':'a'*64,'subject':'WITHHELD',**{k:False for k in ('transcript_content_included','private_content_included','chain_of_thought_included','owner_authority_granted','owner_effect_executed')}}
  self.doc={'schema':'ravenos.chat-sync.durable-current.v1','authority':'RAVEN','owner':'RavenOS temporal composition','payload':self.p,'effect_authority':False,'automatic_carrier_adoption':False}
 def seal(self):
  self.doc['payload_sha256']=digest(self.p)
  self.doc['document_sha256']=digest({k:v for k,v in self.doc.items() if k!='document_sha256'})
  return encode(self.doc)
 def run_projection(self,raw=None,**kw):
  raw=self.seal() if raw is None else raw
  return verified_cursor_projection(raw,**({'trusted_blob':git_blob_sha(raw),'required_work_head':REV,'ancestry_verified':True,'grant_allows_metadata':True}|kw))
 def test_verified_projection(self): self.assertEqual(self.run_projection(),{'settled_head':REV,'sync_digest':'a'*64})
 def test_scope_required(self):
  with self.assertRaises(PermissionError): self.run_projection(grant_allows_metadata=False)
 def test_ancestry_required(self):
  with self.assertRaisesRegex(ValueError,'ancestry'): self.run_projection(ancestry_verified=False)
 def test_stale(self):
  with self.assertRaisesRegex(ValueError,'stale'): self.run_projection(required_work_head='b'*40)
 def test_blob_tamper(self):
  with self.assertRaisesRegex(ValueError,'blob mismatch'): self.run_projection(trusted_blob='b'*40)
 def test_payload_tamper(self):
  self.seal();self.p['sync_digest']='b'*64
  with self.assertRaisesRegex(ValueError,'digest mismatch'): self.run_projection(encode(self.doc))
 def test_document_tamper(self):
  self.seal();self.doc['extra']='unexpected'
  with self.assertRaisesRegex(ValueError,'digest mismatch'): self.run_projection(encode(self.doc))
 def test_containment(self):
  self.p['private_content_included']=True
  with self.assertRaisesRegex(ValueError,'containment'): self.run_projection()
 def test_wrong_owner(self):
  self.doc['owner']='other'
  with self.assertRaisesRegex(ValueError,'owner mismatch'): self.run_projection()
 def test_duplicate_keys(self):
  raw=self.seal();raw=raw[:-1]+b',"authority":"RAVEN"}'
  with self.assertRaisesRegex(ValueError,'duplicate'): self.run_projection(raw)
 def test_bad_sync_digest(self):
  self.p['sync_digest']='private text'
  with self.assertRaisesRegex(ValueError,'coordinates'): self.run_projection()
if __name__=='__main__':unittest.main()
