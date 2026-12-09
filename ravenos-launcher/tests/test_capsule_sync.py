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
if __name__=='__main__':unittest.main()
