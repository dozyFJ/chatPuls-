import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mkdtemp, rm, readFile } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { createServer } from '../server.js';
import { randomUUID } from 'node:crypto';

async function fixture() {
  const directory = await mkdtemp(join(tmpdir(), 'pulse-test-'));
  const file = join(directory, 'data.json');
  let server;
  async function start() {
    server = await createServer({ file });
    await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
    return `http://127.0.0.1:${server.address().port}`;
  }
  async function stop() { await new Promise((resolve, reject) => server.close(error => error ? reject(error) : resolve())); }
  return { file, start, stop, async cleanup() { await rm(directory, { recursive: true, force: true }); } };
}
async function request(base, route, { method = 'GET', token, data } = {}) {
  const response = await fetch(base + route, { method, headers: { ...(token && { Authorization: `Bearer ${token}` }), ...(data !== undefined && { 'Content-Type': 'application/json' }) }, ...(data !== undefined && { body: JSON.stringify(data) }) });
  return { status: response.status, body: await response.json() };
}

test('accounts, private messages, idempotent retry and restart', async () => {
  const f = await fixture();
  let base = await f.start();
  try {
    const register = username => request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } });
    const alice = (await register('Alice')).body.token;
    const bob = (await register('bob')).body.token;
    const carol = (await register('carol')).body.token;
    assert.ok(alice && bob && carol);
    assert.equal((await register('ALICE')).status, 409);
    assert.equal((await request(base, '/v1/login', { method: 'POST', data: { username: 'alice', password: 'wrong-password' } })).status, 401);
    assert.equal((await request(base, '/v1/messages')).status, 401);
    const message = { id: randomUUID(), to: 'bob', text: 'Привет!' };
    const send = () => request(base, '/v1/messages', { method: 'POST', token: alice, data: message });
    const first = await send();
    assert.equal(first.status, 200);
    assert.deepEqual((await send()).body, first.body);
    assert.equal((await request(base, '/v1/messages', { method: 'POST', token: alice, data: { ...message, text: 'другое' } })).status, 409);
    assert.equal((await request(base, '/v1/messages', { method: 'POST', token: alice, data: { id: randomUUID(), to: 'nobody', text: 'test' } })).status, 404);
    assert.deepEqual((await request(base, '/v1/messages', { token: bob })).body.messages.map(m => m.text), ['Привет!']);
    assert.deepEqual((await request(base, '/v1/messages', { token: carol })).body.messages, []);
    assert.deepEqual((await request(base, '/v1/messages?after=1', { token: bob })).body.messages, []);
    assert.equal((await request(base, '/v1/messages?after=-1', { token: bob })).status, 400);
    const persisted = await readFile(f.file, 'utf8');
    assert.ok(!persisted.includes('password-123'));
    assert.ok(!persisted.includes(alice));
    await f.stop();
    base = await f.start();
    assert.equal((await request(base, '/v1/messages', { token: bob })).body.messages.length, 1);
    assert.equal((await request(base, '/v1/login', { method: 'POST', data: { username: 'alice', password: 'password-123' } })).status, 200);
  } finally { await f.stop(); await f.cleanup(); }
});

test('simultaneous registration and retries do not duplicate records', async () => {
  const f = await fixture();
  const base = await f.start();
  try {
    const data = { username: 'same', password: 'password-123' };
    const results = await Promise.all([1, 2].map(() => request(base, '/v1/register', { method: 'POST', data })));
    assert.deepEqual(results.map(r => r.status).sort(), [200, 409]);
    const token = results.find(r => r.status === 200).body.token;
    await request(base, '/v1/register', { method: 'POST', data: { username: 'other', password: 'password-123' } });
    const message = { id: randomUUID(), to: 'other', text: 'hello' };
    const sends = await Promise.all([1, 2].map(() => request(base, '/v1/messages', { method: 'POST', token, data: message })));
    assert.equal(sends[0].body.sequence, sends[1].body.sequence);
    assert.equal((await request(base, '/v1/messages', { token })).body.messages.length, 1);
    assert.equal((await request(base, '/v1/register', { method: 'POST', data: null })).status, 400);
  } finally { await f.stop(); await f.cleanup(); }
});

test('reports, moderation, bans and removal sync', async () => {
  const directory = await mkdtemp(join(tmpdir(), 'pulse-admin-'));
  const adminToken = 'a'.repeat(64);
  const server = await createServer({ file: join(directory, 'data.json'), adminToken });
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  const base = `http://127.0.0.1:${server.address().port}`;
  const admin = async (route, data) => {
    const response = await fetch(base + route, { method: data ? 'POST' : 'GET', headers: { 'X-Pulse-Admin': adminToken, ...(data && { 'Content-Type': 'application/json' }) }, ...(data && { body: JSON.stringify(data) }) });
    return { status: response.status, body: await response.json() };
  };
  try {
    const register = async username => (await request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } })).body.token;
    const alice = await register('alice');
    const bob = await register('bob');
    const spam = { id: randomUUID(), to: 'alice', text: 'купи слона' };
    await request(base, '/v1/messages', { method: 'POST', token: bob, data: spam });

    assert.equal((await fetch(base + '/v1/admin/stats')).status, 401);
    assert.equal((await fetch(base + '/v1/admin/stats', { headers: { 'X-Pulse-Admin': 'b'.repeat(64) } })).status, 401);
    const stats = (await admin('/v1/admin/stats')).body;
    assert.equal(stats.users, 2);
    assert.equal(stats.messages, 1);
    assert.equal(stats.messagesToday, 1);

    assert.equal((await request(base, '/v1/reports', { method: 'POST', token: alice, data: { to: 'bob', id: randomUUID(), reason: 'спам' } })).status, 404);
    assert.equal((await request(base, '/v1/reports', { method: 'POST', token: alice, data: { to: 'bob', id: spam.id, reason: '' } })).status, 400);
    assert.equal((await request(base, '/v1/reports', { method: 'POST', token: alice, data: { to: 'bob', id: spam.id, reason: 'спам' } })).status, 200);
    const reports = (await admin('/v1/admin/reports')).body.reports;
    assert.equal(reports.length, 1);
    assert.equal(reports[0].text, 'купи слона');
    assert.equal(reports[0].reporter, 'alice');

    assert.equal((await admin('/v1/admin/reports', { id: reports[0].id, action: 'delete_ban' })).status, 200);
    assert.equal((await admin('/v1/admin/reports')).body.reports.length, 0);
    const synced = (await request(base, '/v1/messages', { token: alice })).body;
    assert.deepEqual(synced.messages, []);
    assert.deepEqual(synced.removed.map(r => r.id), [spam.id]);
    assert.deepEqual((await request(base, `/v1/messages?removed=${synced.removed[0].rseq}`, { token: alice })).body.removed, []);

    assert.equal((await request(base, '/v1/messages', { token: bob })).status, 401);
    assert.equal((await request(base, '/v1/login', { method: 'POST', data: { username: 'bob', password: 'password-123' } })).status, 403);
    const users = (await admin('/v1/admin/users?q=bo')).body.users;
    assert.deepEqual(users.map(u => [u.name, u.banned]), [['bob', true]]);
    assert.equal((await admin('/v1/admin/users', { name: 'bob', action: 'unban' })).status, 200);
    assert.equal((await request(base, '/v1/login', { method: 'POST', data: { username: 'bob', password: 'password-123' } })).status, 200);
    assert.equal((await admin('/v1/admin/stats')).body.banned, 0);
  } finally {
    await new Promise(resolve => server.close(resolve));
    await rm(directory, { recursive: true, force: true });
  }
});

test('first start creates an admin key once', async () => {
  const directory = await mkdtemp(join(tmpdir(), 'pulse-key-'));
  const file = join(directory, 'data.json');
  try {
    const first = await createServer({ file });
    assert.match(first.createdAdminToken, /^[a-f0-9]{64}$/);
    const second = await createServer({ file });
    assert.equal(second.createdAdminToken, null);
    assert.ok(!(await readFile(file, 'utf8')).includes(first.createdAdminToken));
  } finally { await rm(directory, { recursive: true, force: true }); }
});

test('roles: superadmin appoints admins, admins cannot touch admins', async () => {
  const directory = await mkdtemp(join(tmpdir(), 'pulse-roles-'));
  const key = 'c'.repeat(64);
  const server = await createServer({ file: join(directory, 'data.json'), adminToken: key });
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  const base = `http://127.0.0.1:${server.address().port}`;
  const call = async (route, { token, admin, data } = {}) => {
    const headers = { ...(token && { Authorization: `Bearer ${token}` }), ...(admin && { 'X-Pulse-Admin': admin }), ...(data && { 'Content-Type': 'application/json' }) };
    const response = await fetch(base + route, { method: data ? 'POST' : 'GET', headers, ...(data && { body: JSON.stringify(data) }) });
    return { status: response.status, body: await response.json() };
  };
  try {
    const register = async username => (await call('/v1/register', { data: { username, password: 'password-123' } })).body.token;
    const boss = await register('dzfx');
    const mod = await register('mod');
    const user = await register('user');
    const other = await register('other');
    assert.equal((await call('/v1/admin/me', { token: boss })).status, 401);
    assert.equal((await call('/v1/admin/roles', { admin: key, data: { name: 'dzfx', role: 'superadmin' } })).status, 200);
    assert.deepEqual((await call('/v1/admin/me', { token: boss })).body, { name: 'dzfx', role: 'superadmin' });
    assert.equal((await call('/v1/admin/roles', { token: boss, data: { name: 'mod', role: 'admin' } })).status, 200);
    assert.equal((await call('/v1/admin/roles', { token: boss, data: { name: 'other', role: 'superadmin' } })).status, 403);
    assert.equal((await call('/v1/admin/roles', { token: mod, data: { name: 'user', role: 'admin' } })).status, 403);
    const users = (await call('/v1/admin/users', { token: mod })).body.users;
    assert.equal(users.find(u => u.name === 'dzfx').role, 'superadmin');
    assert.equal((await call('/v1/admin/users', { token: mod, data: { name: 'dzfx', action: 'ban' } })).status, 403);
    assert.equal((await call('/v1/admin/users', { token: mod, data: { name: 'mod', action: 'ban' } })).status, 403);
    assert.equal((await call('/v1/admin/users', { token: mod, data: { name: 'user', action: 'ban' } })).status, 200);
    assert.equal((await call('/v1/admin/users', { token: boss, data: { name: 'mod', action: 'logout' } })).status, 200);
    assert.equal((await call('/v1/admin/me', { token: mod })).status, 401);
    assert.equal((await call('/v1/admin/stats', { token: user })).status, 401);
    assert.equal((await call('/v1/admin/stats', { token: other })).status, 401);
  } finally {
    await new Promise(resolve => server.close(resolve));
    await rm(directory, { recursive: true, force: true });
  }
});

test('pulse of friendship: follows, levels, audiences, feed, stories, profiles', async () => {
  const directory = await mkdtemp(join(tmpdir(), 'pulse-social-'));
  const server = await createServer({ file: join(directory, 'data.json'), adminToken: 'd'.repeat(64) });
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  const base = `http://127.0.0.1:${server.address().port}`;
  const call = async (route, token, data) => {
    const response = await fetch(base + route, { method: data ? 'POST' : 'GET', headers: { Authorization: `Bearer ${token}`, ...(data && { 'Content-Type': 'application/json' }) }, ...(data && { body: JSON.stringify(data) }) });
    return { status: response.status, body: await response.json() };
  };
  try {
    const register = async username => (await request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } })).body.token;
    const ann = await register('ann');
    const ben = await register('ben');
    const cat = await register('cat');
    assert.equal((await call('/v1/follow', ann, { name: 'ben', follow: true })).body.level, 'following');
    assert.equal((await call('/v1/profile?name=ann', ben)).body.level, 'follower');
    assert.equal((await call('/v1/follow', ben, { name: 'ann', follow: true })).body.level, 'friend');
    await call('/v1/follow', cat, { name: 'ann', follow: true });

    await call('/v1/posts', ann, { text: 'для всех', audience: 'all' });
    await call('/v1/posts', ann, { text: 'для друзей', audience: 'friends' });
    await call('/v1/posts', ann, { text: 'для близких', audience: 'close' });
    assert.deepEqual((await call('/v1/feed', ben)).body.posts.map(p => p.text), ['для друзей', 'для всех']);
    assert.deepEqual((await call('/v1/feed', cat)).body.posts.map(p => p.text), ['для всех']);
    assert.deepEqual((await call('/v1/posts?name=ann', cat)).body.posts.map(p => p.text), ['для всех']);

    for (let i = 0; i < 6; i++) {
      await call('/v1/messages', ann, { id: randomUUID(), to: 'ben', text: 'привет ' + i });
      await call('/v1/messages', ben, { id: randomUUID(), to: 'ann', text: 'и тебе ' + i });
    }
    const close = (await call('/v1/profile?name=ben', ann)).body;
    assert.equal(close.level, 'close');
    assert.ok(close.pulse >= 60);
    assert.deepEqual((await call('/v1/feed', ben)).body.posts.map(p => p.text), ['для близких', 'для друзей', 'для всех']);

    assert.equal((await call('/v1/stories', ann, { image: 'aGVsbG8=', audience: 'friends' })).status, 200);
    assert.deepEqual((await call('/v1/stories', ben)).body.stories.map(s => s.name), ['ann']);
    assert.deepEqual((await call('/v1/stories', cat)).body.stories, []);
    assert.equal((await call('/v1/story?name=ann', cat)).status, 404);
    assert.equal((await call('/v1/story?name=ann', ben)).body.image, 'aGVsbG8=');

    assert.equal((await call('/v1/profile', ann, { displayName: 'Анна', avatar: 'YXZh' })).status, 200);
    const profile = (await call('/v1/profile?name=ann', cat)).body;
    assert.equal(profile.displayName, 'Анна');
    assert.equal(profile.avatar, 'YXZh');
    assert.equal(profile.followers, 2);
    assert.equal(profile.friends, 1);
    const friends = (await call('/v1/friends', ann)).body;
    assert.deepEqual(friends.people.map(p => [p.name, p.level]), [['ben', 'close'], ['cat', 'follower']]);
    assert.equal((await call('/v1/people?q=c', ann)).body.people[0].name, 'cat');
    assert.equal((await call('/v1/follow', ann, { name: 'ann', follow: true })).status, 400);
  } finally {
    await new Promise(resolve => server.close(resolve));
    await rm(directory, { recursive: true, force: true });
  }
});

test('end-to-end encryption: public keys, long ciphertext, reports carry reporter text', async () => {
  const f = await fixture();
  const base = await f.start();
  try {
    const register = username => request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } });
    const alice = (await register('alice')).body.token;
    const bob = (await register('bob')).body.token;
    const key = Buffer.alloc(91, 7).toString('base64');
    assert.equal((await request(base, '/v1/keys?name=alice', { token: bob })).status, 404);
    assert.equal((await request(base, '/v1/keys', { method: 'POST', token: alice, data: { key: 'short' } })).status, 400);
    assert.equal((await request(base, '/v1/keys', { method: 'POST', token: alice, data: { key } })).status, 200);
    const fetched = await request(base, '/v1/keys?name=alice', { token: bob });
    assert.equal(fetched.status, 200);
    assert.equal(fetched.body.key, key);
    const cipher = 'e2e1:' + 'A'.repeat(6000);
    const id = randomUUID();
    assert.equal((await request(base, '/v1/messages', { method: 'POST', token: alice, data: { id, to: 'bob', text: cipher } })).status, 200);
    assert.equal((await request(base, '/v1/messages', { method: 'POST', token: alice, data: { id: randomUUID(), to: 'bob', text: 'x'.repeat(6000) } })).status, 400);
    assert.equal((await request(base, '/v1/reports', { method: 'POST', token: bob, data: { to: 'alice', id, reason: 'Спам', text: 'плохие слова' } })).status, 200);
    const saved = JSON.parse(await readFile(f.file, 'utf8'));
    assert.equal(saved.reports.at(-1).text, '[расшифровано заявителем] плохие слова');
  } finally {
    await f.stop();
    await f.cleanup();
  }
});

test('communities: create, list sections, join and leave', async () => {
  const f = await fixture();
  const base = await f.start();
  try {
    const register = username => request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } });
    const alice = (await register('alice')).body.token;
    const bob = (await register('bob')).body.token;
    assert.equal((await request(base, '/v1/communities', { method: 'POST', token: alice, data: { name: 'x', category: 1 } })).status, 400);
    const created = await request(base, '/v1/communities', { method: 'POST', token: alice, data: { name: 'Геймеры', category: 1, description: 'Игры' } });
    assert.equal(created.status, 200);
    assert.equal(created.body.members, 1);
    assert.equal((await request(base, '/v1/communities', { method: 'POST', token: bob, data: { name: 'геймеры', category: 1 } })).status, 409);
    let lists = (await request(base, '/v1/communities', { token: bob })).body;
    assert.equal(lists.recommended.length, 1);
    assert.equal(lists.mine.length, 0);
    const joined = await request(base, '/v1/communities/join', { method: 'POST', token: bob, data: { id: created.body.id, join: true } });
    assert.equal(joined.body.members, 2);
    lists = (await request(base, '/v1/communities?category=1', { token: bob })).body;
    assert.equal(lists.joined.length, 1);
    assert.equal((await request(base, '/v1/communities?category=2', { token: bob })).body.joined.length, 0);
    assert.equal((await request(base, '/v1/communities', { token: alice })).body.mine.length, 1);
    assert.equal((await request(base, '/v1/communities/join', { method: 'POST', token: alice, data: { id: created.body.id, join: false } })).status, 409);
    assert.equal((await request(base, '/v1/communities/join', { method: 'POST', token: bob, data: { id: created.body.id, join: false } })).body.members, 1);
  } finally {
    await f.stop();
    await f.cleanup();
  }
});

test('community posts: members only, feed from joined communities', async () => {
  const f = await fixture();
  const base = await f.start();
  try {
    const register = username => request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } });
    const alice = (await register('alice')).body.token;
    const bob = (await register('bob')).body.token;
    const club = (await request(base, '/v1/communities', { method: 'POST', token: alice, data: { name: 'Клуб', category: 0 } })).body;
    assert.equal((await request(base, '/v1/communities/posts', { method: 'POST', token: bob, data: { id: club.id, text: 'привет' } })).status, 403);
    const post = await request(base, '/v1/communities/posts', { method: 'POST', token: alice, data: { id: club.id, text: 'Добро пожаловать' } });
    assert.equal(post.status, 200);
    assert.equal(post.body.communityName, 'Клуб');
    assert.equal((await request(base, '/v1/communities/feed', { token: bob })).body.posts.length, 0);
    assert.equal((await request(base, `/v1/communities/feed?id=${club.id}`, { token: bob })).status, 403);
    assert.equal((await request(base, '/v1/communities/feed?id=999', { token: bob })).status, 404);
    assert.equal((await request(base, `/v1/communities/feed?id=${club.id}`, { token: alice })).body.posts.length, 1);
    await request(base, '/v1/communities/join', { method: 'POST', token: bob, data: { id: club.id, join: true } });
    const feed = (await request(base, '/v1/communities/feed', { token: bob })).body.posts;
    assert.equal(feed.length, 1);
    assert.equal(feed[0].text, 'Добро пожаловать');
  } finally {
    await f.stop();
    await f.cleanup();
  }
});

test('reactions and comments on wall and community posts', async () => {
  const f = await fixture();
  const base = await f.start();
  try {
    const register = username => request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } });
    const alice = (await register('alice')).body.token;
    const bob = (await register('bob')).body.token;
    const post = (await request(base, '/v1/posts', { method: 'POST', token: alice, data: { text: 'Привет', audience: 'all' } })).body;
    await request(base, '/v1/follow', { method: 'POST', token: bob, data: { name: 'alice', follow: true } });
    let r = await request(base, '/v1/reactions', { method: 'POST', token: bob, data: { kind: 'post', id: post.id, reaction: 'like' } });
    assert.equal(r.body.counts.like, 1);
    assert.equal(r.body.mine, 'like');
    r = await request(base, '/v1/reactions', { method: 'POST', token: bob, data: { kind: 'post', id: post.id, reaction: 'fire' } });
    assert.equal(r.body.counts.like, undefined);
    assert.equal(r.body.counts.fire, 1);
    r = await request(base, '/v1/reactions', { method: 'POST', token: bob, data: { kind: 'post', id: post.id, reaction: 'fire' } });
    assert.equal(r.body.mine, null);
    assert.equal((await request(base, '/v1/reactions', { method: 'POST', token: bob, data: { kind: 'post', id: post.id, reaction: 'nope' } })).status, 400);
    for (const extra of ['sad', 'clap', 'party']) {
      r = await request(base, '/v1/reactions', { method: 'POST', token: bob, data: { kind: 'post', id: post.id, reaction: extra } });
      assert.equal(r.body.counts[extra], 1);
    }
    r = await request(base, '/v1/reactions', { method: 'POST', token: bob, data: { kind: 'post', id: post.id, reaction: null } });
    assert.equal(r.body.mine, null);
    assert.equal((await request(base, '/v1/comments', { method: 'POST', token: bob, data: { kind: 'post', id: post.id, text: 'Круто!' } })).status, 200);
    const comments = (await request(base, `/v1/comments?kind=post&id=${post.id}`, { token: alice })).body.comments;
    assert.equal(comments.length, 1);
    assert.equal(comments[0].author, 'bob');
    const batch = (await request(base, `/v1/reactions?kind=post&ids=${post.id}`, { token: alice })).body.items;
    assert.equal(batch[0].comments, 1);
    const club = (await request(base, '/v1/communities', { method: 'POST', token: alice, data: { name: 'Клуб', category: 0 } })).body;
    const cpost = (await request(base, '/v1/communities/posts', { method: 'POST', token: alice, data: { id: club.id, text: 'Всем привет' } })).body;
    assert.equal((await request(base, '/v1/comments', { method: 'POST', token: bob, data: { kind: 'cpost', id: cpost.id, text: 'я тут' } })).status, 404);
    await request(base, '/v1/communities/join', { method: 'POST', token: bob, data: { id: club.id, join: true } });
    assert.equal((await request(base, '/v1/reactions', { method: 'POST', token: bob, data: { kind: 'cpost', id: cpost.id, reaction: 'love' } })).body.counts.love, 1);
  } finally {
    await f.stop();
    await f.cleanup();
  }
});

test('posts with images: hasImage in feeds, image via /v1/media', async () => {
  const f = await fixture();
  const base = await f.start();
  try {
    const register = username => request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } });
    const alice = (await register('alice')).body.token;
    const bob = (await register('bob')).body.token;
    const image = Buffer.from('GIF89a-test').toString('base64');
    const post = await request(base, '/v1/posts', { method: 'POST', token: alice, data: { text: '', image, audience: 'all' } });
    assert.equal(post.status, 200);
    assert.equal(post.body.hasImage, true);
    assert.equal(post.body.image, undefined);
    assert.equal((await request(base, '/v1/posts', { method: 'POST', token: alice, data: { text: '', audience: 'all' } })).status, 400);
    assert.equal((await request(base, `/v1/media?kind=post&id=${post.body.id}`, { token: bob })).status, 404);
    await request(base, '/v1/follow', { method: 'POST', token: bob, data: { name: 'alice', follow: true } });
    const feed = (await request(base, '/v1/feed', { token: bob })).body.posts;
    assert.equal(feed[0].hasImage, true);
    assert.equal(feed[0].image, undefined);
    assert.equal((await request(base, `/v1/media?kind=post&id=${post.body.id}`, { token: bob })).body.image, image);
  } finally {
    await f.stop();
    await f.cleanup();
  }
});

test('community channels: members-only group chat', async () => {
  const f = await fixture();
  const base = await f.start();
  try {
    const register = username => request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } });
    const alice = (await register('alice')).body.token;
    const bob = (await register('bob')).body.token;
    const club = (await request(base, '/v1/communities', { method: 'POST', token: alice, data: { name: 'Клуб', category: 0 } })).body;
    const send = (token, channel, text) => request(base, '/v1/communities/messages', { method: 'POST', token, data: { id: club.id, channel, text } });
    assert.equal((await send(alice, 'general', 'Привет всем')).status, 200);
    assert.equal((await send(alice, 'nope', 'x')).status, 400);
    assert.equal((await send(bob, 'general', 'я тут')).status, 403);
    assert.equal((await request(base, `/v1/communities/messages?id=${club.id}&channel=general`, { token: bob })).status, 403);
    await request(base, '/v1/communities/join', { method: 'POST', token: bob, data: { id: club.id, join: true } });
    const second = await send(bob, 'general', 'я тут');
    assert.equal(second.status, 200);
    await send(bob, 'flood', 'флуд');
    const all = (await request(base, `/v1/communities/messages?id=${club.id}&channel=general`, { token: bob })).body.messages;
    assert.deepEqual(all.map(m => m.text), ['Привет всем', 'я тут']);
    const after = (await request(base, `/v1/communities/messages?id=${club.id}&channel=general&after=${all[0].id}`, { token: alice })).body.messages;
    assert.deepEqual(after.map(m => m.author), ['bob']);
    assert.equal((await request(base, '/v1/communities/messages?id=999&channel=general', { token: bob })).status, 404);
  } finally {
    await f.stop();
    await f.cleanup();
  }
});

test('community custom channels: owner creates, private needs password', async () => {
  const f = await fixture();
  const base = await f.start();
  try {
    const register = username => request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } });
    const alice = (await register('alice')).body.token;
    const bob = (await register('bob')).body.token;
    const club = (await request(base, '/v1/communities', { method: 'POST', token: alice, data: { name: 'Клуб', category: 0 } })).body;
    await request(base, '/v1/communities/join', { method: 'POST', token: bob, data: { id: club.id, join: true } });
    const create = (token, data) => request(base, '/v1/communities/channels', { method: 'POST', token, data: { id: club.id, ...data } });
    assert.equal((await create(bob, { name: 'чужой' })).status, 403);
    const open = (await create(alice, { name: 'мемы' })).body;
    const secret = (await create(alice, { name: 'админы', password: 'tajna' })).body;
    assert.equal(secret.private, true);
    const list = (await request(base, `/v1/communities/channels?id=${club.id}`, { token: bob })).body.channels;
    assert.deepEqual(list.map(c => c.key), ['general', 'flood', open.key, secret.key]);
    assert.equal(list[3].unlocked, false);
    const say = (token, channel) => request(base, '/v1/communities/messages', { method: 'POST', token, data: { id: club.id, channel, text: 'hi' } });
    assert.equal((await say(bob, open.key)).status, 200);
    assert.equal((await say(bob, secret.key)).status, 403);
    assert.equal((await say(alice, secret.key)).status, 200);
    const unlock = password => request(base, '/v1/communities/channels/unlock', { method: 'POST', token: bob, data: { id: club.id, channel: secret.key, password } });
    assert.equal((await unlock('wrong')).status, 403);
    assert.equal((await unlock('tajna')).status, 200);
    assert.equal((await say(bob, secret.key)).status, 200);
    assert.equal((await say(bob, 'c999')).status, 404);
  } finally {
    await f.stop();
    await f.cleanup();
  }
});

test('voice messages and call signalling on the Node server', async () => {
  const f = await fixture();
  const base = await f.start();
  try {
    const register = username => request(base, '/v1/register', { method: 'POST', data: { username, password: 'password-123' } });
    const alice = (await register('alice')).body.token;
    const bob = (await register('bob')).body.token;
    const audio = Buffer.from('fake-ogg-audio-bytes-1234').toString('base64'); // 24 байта → 32 символа без «=»
    const voice = { id: randomUUID(), to: 'bob', text: 'Голосовое сообщение', audio };
    const sent = await request(base, '/v1/voice', { method: 'POST', token: alice, data: voice });
    assert.equal(sent.status, 200);
    assert.equal(sent.body.audio, audio);
    assert.equal((await request(base, '/v1/voice', { method: 'POST', token: alice, data: { ...voice, id: randomUUID(), audio: 'not base64!' } })).status, 400);
    const inbox = (await request(base, '/v1/messages?after=0', { token: bob })).body.messages;
    assert.equal(inbox[0].audio, audio);
    const id = randomUUID();
    const offer = await request(base, '/v1/calls', { method: 'POST', token: alice, data: { id, action: 'offer', to: 'bob', sdp: 'v=0 offer' } });
    assert.equal(offer.body.state, 'ringing');
    assert.equal((await request(base, '/v1/calls', { method: 'POST', token: alice, data: { id: randomUUID(), action: 'offer', to: 'bob', sdp: 'v=0 x' } })).status, 409);
    const ringing = (await request(base, '/v1/calls', { token: bob })).body.calls;
    assert.equal(ringing[0].offer, 'v=0 offer');
    assert.equal((await request(base, '/v1/calls', { method: 'POST', token: alice, data: { id, action: 'answer', sdp: 'v=0 a' } })).status, 400); // ответить может только вызываемый
    // видео-SDP длиннее 16 КБ тоже проходит
    const bigId = randomUUID();
    const big = await request(base, '/v1/calls', { method: 'POST', token: alice, data: { id: bigId, action: 'offer', to: 'carl', sdp: 'v=0 ' + 'a=x\r\n'.repeat(4000) } });
    assert.equal(big.status, 404); // carl нет — но тело и SDP приняты, ответ не 400
    const answered = await request(base, '/v1/calls', { method: 'POST', token: bob, data: { id, action: 'answer', sdp: 'v=0 answer' } });
    assert.equal(answered.body.state, 'answered');
    assert.equal((await request(base, '/v1/calls', { token: alice })).body.calls[0].answer, 'v=0 answer');
    const ended = await request(base, '/v1/calls', { method: 'POST', token: alice, data: { id, action: 'end' } });
    assert.equal(ended.body.state, 'ended');
    assert.equal((await request(base, '/v1/calls', { method: 'POST', token: alice, data: { id: randomUUID(), action: 'offer', to: 'nobody', sdp: 'v=0' } })).status, 404);
  } finally {
    await f.stop();
    await f.cleanup();
  }
});

test('ICE servers: STUN always, TURN with time-limited credentials when configured', async () => {
  const directory = await mkdtemp(join(tmpdir(), 'pulse-turn-'));
  const server = await createServer({ file: join(directory, 'data.json'), turnSecret: 'secret', turnHost: 'turn.example' });
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve));
  const base = `http://127.0.0.1:${server.address().port}`;
  try {
    assert.equal((await request(base, '/v1/turn')).status, 401);
    const token = (await request(base, '/v1/register', { method: 'POST', data: { username: 'alice', password: 'password-123' } })).body.token;
    const ice = (await request(base, '/v1/turn', { token })).body.iceServers;
    assert.ok(ice[0].urls.includes('turn:turn.example:3478?transport=udp'));
    assert.match(ice[0].username, /^\d+:alice$/);
    assert.ok(ice[0].credential.length > 10);
    assert.ok(ice.some(s => s.urls.includes('stun:stun.l.google.com:19302')));
  } finally {
    await new Promise(resolve => server.close(resolve));
    await rm(directory, { recursive: true, force: true });
  }
});
