import http from 'node:http';
import { randomBytes, createHash, createHmac, scrypt as scryptCallback, timingSafeEqual } from 'node:crypto';
import { readFile, rename, writeFile, mkdir } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { promisify } from 'node:util';
import { pathToFileURL } from 'node:url';

const scrypt = promisify(scryptCallback);
const usernamePattern = /^[a-z0-9_]{3,32}$/;
const idPattern = /^[a-f0-9-]{36}$/;
const sessionLifetime = 30 * 24 * 60 * 60 * 1000;
const hash = value => createHash('sha256').update(value).digest('hex');
const normalized = value => typeof value === 'string' ? value.trim().toLowerCase() : '';
const validUser = value => usernamePattern.test(value) && !['__proto__', 'constructor', 'prototype'].includes(value);

const adminPattern = /^[a-f0-9]{64}$/;
const day = 24 * 60 * 60 * 1000;
const reportReasons = 300;

/**
 * adminToken — ключ для приложения chatPuls Admin. Если не передан, берётся сохранённый,
 * а при первом запуске создаётся новый и возвращается в server.createdAdminToken.
 */
export async function createServer({ file, adminToken, turnSecret = process.env.PULSE_TURN_SECRET || '', turnHost = process.env.PULSE_TURN_HOST || '' }) {
  let state;
  try { state = JSON.parse(await readFile(file, 'utf8')); }
  catch (error) {
    if (error.code !== 'ENOENT') throw error;
    state = { users: {}, sessions: {}, messages: [], nextSequence: 1 };
  }
  state.banned ??= {};
  state.reports ??= [];
  state.nextReport ??= 1;
  state.removed ??= [];
  state.nextRemoval ??= 1;
  state.roles ??= {};
  state.follows ??= {};
  state.profiles ??= {};
  state.posts ??= [];
  state.nextPost ??= 1;
  state.stories ??= {};
  state.keys ??= {};
  state.communities ??= [];
  state.nextCommunity ??= 1;
  state.communityPosts ??= [];
  state.nextCommunityPost ??= 1;
  state.communityMessages ??= [];
  state.communityChannels ??= [];
  state.nextCommunityChannel ??= 1;
  state.nextCommunityMessage ??= 1;
  state.reactions ??= {};
  state.comments ??= [];
  state.nextComment ??= 1;
  // Демо-сообщества: включаются переменной окружения LUNAX_DEMO=1 (один раз, если сообществ ещё нет).
  if (process.env.LUNAX_DEMO === '1' && state.communities.length === 0) {
    const demo = [['chatPuls Чат', 0, 'Общий чат пользователей chatPuls: знакомства и болтовня.'], ['Геймеры', 1, 'Во что играем, ищем тиммейтов.'],
      ['Музыка на вечер', 2, 'Делимся треками и плейлистами.'], ['Учим Java', 3, 'Вопросы, задачи и полезные материалы.'],
      ['Android-разработка', 4, 'Приложения, лаунчеры, кастомные прошивки.'], ['Футбол', 5, 'Матчи, прогнозы и обсуждения.']];
    for (const [name, category, description] of demo) {
      state.communities.push({ id: state.nextCommunity++, name, category, description: description + ' (демо)', owner: 'lunax', members: ['lunax'], created: Date.now() });
    }
  }
  let createdAdminToken = null;
  if (adminToken !== undefined) {
    if (!adminPattern.test(adminToken)) throw new Error('admin token must be 64 hex characters');
    state.adminHash = hash(adminToken);
  } else if (!state.adminHash) {
    createdAdminToken = randomBytes(32).toString('hex');
    state.adminHash = hash(createdAdminToken);
  }
  let writes = Promise.resolve();
  async function change(fn) {
    const job = writes.then(async () => {
      // Commit a copy only after it has been written, so a failed write cannot be acknowledged later.
      const next = structuredClone(state);
      const result = await fn(next);
      await mkdir(dirname(file), { recursive: true });
      await writeFile(file + '.tmp', JSON.stringify(next), { mode: 0o600 });
      await rename(file + '.tmp', file);
      state = next;
      return result;
    });
    writes = job.catch(() => {});
    return job;
  }
  const attempts = new Map();
  // За HTTPS-прокси (Caddy из deploy/install.sh) все запросы приходят с 127.0.0.1. С PULSE_TRUST_PROXY=1
  // берём адрес клиента из последней записи X-Forwarded-For — её дописывает сам прокси, подделать нельзя.
  const trustProxy = process.env.PULSE_TRUST_PROXY === '1';
  function clientIp(req) {
    const direct = req.socket.remoteAddress || 'unknown';
    if (!trustProxy || (direct !== '127.0.0.1' && direct !== '::1' && direct !== '::ffff:127.0.0.1')) return direct;
    const header = req.headers['x-forwarded-for'];
    const last = typeof header === 'string' ? header.split(',').pop().trim() : '';
    return last && last.length <= 64 ? last : direct;
  }
  function allowed(ip) {
    const now = Date.now();
    const entry = attempts.get(ip);
    if (!entry || now - entry.start >= 60_000) {
      if (attempts.size >= 10_000) {
        for (const [key, value] of attempts) if (now - value.start >= 60_000) attempts.delete(key);
        if (attempts.size >= 10_000) return false;
      }
      attempts.set(ip, { start: now, count: 1 });
      return true;
    }
    return ++entry.count <= 30;
  }
  function reply(res, code, body) {
    res.writeHead(code, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff' });
    res.end(JSON.stringify(body));
  }
  // ---- Голосовые и звонки ----
  const calls = new Map();
  function validAudio(audio) {
    if (typeof audio !== 'string' || !audio || audio.length > 96_000 || audio.length % 4 !== 0 || !base64Pattern.test(audio)) return '';
    return Buffer.from(audio, 'base64').length > 0 ? audio : '';
  }
  const live = call => call.state === 'ringing' || call.state === 'answered';
  function pruneCalls() {
    const now = Date.now();
    for (const call of calls.values()) {
      if ((call.state === 'ringing' && now - call.changed > 60_000)
          || (call.state === 'answered' && now - Math.min(call.callerSeen, call.calleeSeen) > 45_000)) {
        call.state = 'ended';
        call.changed = now;
      }
    }
    for (const [id, call] of calls) if (!live(call) && now - call.changed > 20_000) calls.delete(id);
    return now;
  }
  function callView(call) {
    const out = { id: call.id, from: call.from, to: call.to, state: call.state };
    if (call.state === 'ringing') out.offer = call.offer;
    if (call.state === 'answered') out.answer = call.answer;
    if (call.state === 'ended' && call.reason) out.reason = call.reason;
    return out;
  }

  async function body(req, limit = 16_384) {
    let size = 0;
    const chunks = [];
    for await (const chunk of req) {
      size += chunk.length;
      if (size > limit) throw new Error('body too large');
      chunks.push(chunk);
    }
    return JSON.parse(Buffer.concat(chunks).toString('utf8'));
  }
  function session(req) {
    const match = /^Bearer ([a-f0-9]{64})$/.exec(req.headers.authorization || '');
    if (!match) return null;
    const info = state.sessions[hash(match[1])];
    return info && info.expires > Date.now() ? info.user : null;
  }
  function isAdmin(req) {
    const value = req.headers['x-pulse-admin'] || '';
    if (!adminPattern.test(value)) return false;
    const expected = Buffer.from(state.adminHash, 'hex');
    const actual = Buffer.from(hash(value), 'hex');
    return expected.length === actual.length && timingSafeEqual(expected, actual);
  }
  async function json(req, res, limit) {
    let input;
    try { input = await body(req, limit); } catch { reply(res, 400, { error: 'invalid request' }); return null; }
    if (!input || typeof input !== 'object' || Array.isArray(input)) { reply(res, 400, { error: 'invalid request' }); return null; }
    return input;
  }
  // ---- «Пульс дружбы»: подписки, друзья, близкие, профили, стена, истории ----
  const audiences = ['all', 'friends', 'close'];
  const base64Pattern = /^[A-Za-z0-9+/]*={0,2}$/;
  // Каналы сообщества: два встроенных (общий, флуд) + свои каналы владельца, в т. ч. приватные с паролем.
  const channelPattern = /^(general|flood|c\d{1,9})$/;
  const channelView = (community, channel, user) => ({
    key: 'c' + channel.id, name: channel.name, private: Boolean(channel.password),
    unlocked: !channel.password || community.owner === user || channel.unlocked.includes(user),
  });
  const channelsOf = (community, user) => [
    { key: 'general', name: 'общий', private: false, unlocked: true },
    { key: 'flood', name: 'флуд', private: false, unlocked: true },
    ...state.communityChannels.filter(c => c.community === community.id).map(c => channelView(community, c, user)),
  ];
  const customChannel = (community, key) => key.startsWith('c')
    ? state.communityChannels.find(c => c.community === community.id && c.id === Number(key.slice(1))) : null;
  // Фото/GIF в записях: необязательное поле image (base64, до 500 000 символов). В лентах отдаём только hasImage,
  // саму картинку — отдельно через GET /v1/media, чтобы ленты оставались лёгкими.
  const postImage = value => value === undefined || value === null || value === '' ? null
    : (typeof value === 'string' && value.length <= 500_000 && base64Pattern.test(value) ? value : false);
  const light = ({ image, ...rest }) => ({ ...rest, hasImage: Boolean(image) });
  const pulseWindow = 14 * day;
  const storyLifetime = day;
  const follows = (a, b) => Boolean(state.follows[a]?.[b]);
  /** Пульс пары 0–100: растёт, когда переписка идёт в обе стороны за последние 14 дней. */
  function pulse(a, b) {
    const since = Date.now() - pulseWindow;
    let ab = 0, ba = 0;
    for (const m of state.messages) {
      if (m.time < since) continue;
      if (m.from === a && m.to === b) ab++;
      else if (m.from === b && m.to === a) ba++;
    }
    return Math.min(100, Math.round(25 * Math.log2(1 + Math.min(ab, ba))));
  }
  /** Отношение viewer → target: none | following | follower | friend | close. */
  function relation(viewer, target) {
    if (viewer === target) return { level: 'self', pulse: 100, following: false, followsMe: false };
    const following = follows(viewer, target);
    const followsMe = follows(target, viewer);
    const score = following && followsMe ? pulse(viewer, target) : 0;
    const level = following && followsMe ? (score >= 60 ? 'close' : 'friend') : following ? 'following' : followsMe ? 'follower' : 'none';
    return { level, pulse: score, following, followsMe };
  }
  function canSee(viewer, author, audience) {
    if (viewer === author) return true;
    const level = relation(viewer, author).level;
    if (audience === 'close') return level === 'close';
    if (audience === 'friends') return level === 'friend' || level === 'close';
    return level !== 'none' && level !== 'follower';
  }
  function person(viewer, name) {
    const profile = state.profiles[name] || {};
    return { name, displayName: profile.displayName || '', hasAvatar: Boolean(profile.avatar), ...relation(viewer, name) };
  }
  function counts(name) {
    let followers = 0, following = 0, friends = 0;
    for (const [a, targets] of Object.entries(state.follows)) {
      for (const b of Object.keys(targets)) {
        if (b === name) { followers++; if (follows(name, a)) friends++; }
        if (a === name) following++;
      }
    }
    return { followers, following, friends };
  }
  const liveStory = name => {
    const story = state.stories[name];
    return story && Date.now() - story.time < storyLifetime ? story : null;
  };
  async function social(req, res, url, user) {
    const method = req.method;
    const path = url.pathname;
    if (method === 'GET' && path === '/v1/people') {
      const query = normalized(url.searchParams.get('q') || '');
      const people = Object.keys(state.users).filter(n => n !== user && n.includes(query) && !Object.hasOwn(state.banned, n))
        .map(n => person(user, n)).sort((a, b) => b.pulse - a.pulse || a.name.localeCompare(b.name)).slice(0, 50);
      return reply(res, 200, { people });
    }
    // Сквозное шифрование: публичный ключ (EC P-256, X.509, base64). Сервер хранит только публичные ключи.
    if (method === 'POST' && path === '/v1/keys') {
      const input = await json(req, res);
      if (!input) return;
      if (typeof input.key !== 'string' || input.key.length < 60 || input.key.length > 300 || !base64Pattern.test(input.key))
        return reply(res, 400, { error: 'invalid key' });
      await change(next => { next.keys[user] = { key: input.key, time: Date.now() }; });
      return reply(res, 200, { ok: true });
    }
    if (method === 'GET' && path === '/v1/keys') {
      const name = normalized(url.searchParams.get('name') || '');
      const entry = state.keys[name];
      if (!Object.hasOwn(state.users, name) || !entry) return reply(res, 404, { error: 'not found' });
      return reply(res, 200, { name, key: entry.key });
    }
    // Сообщества: создать, список (мои / подписки / рекомендуемые), вступить или выйти.
    const communityView = c => ({
      id: c.id, name: c.name, category: c.category, description: c.description, owner: c.owner,
      members: c.members.length, joined: c.members.includes(user),
    });
    if (method === 'GET' && path === '/v1/communities') {
      const raw = url.searchParams.get('category');
      const category = raw === null || raw === '' ? null : Number(raw);
      const visible = state.communities.filter(c => category === null || c.category === category);
      const mine = visible.filter(c => c.owner === user).map(communityView);
      const joined = visible.filter(c => c.owner !== user && c.members.includes(user)).map(communityView);
      const recommended = visible.filter(c => !c.members.includes(user))
        .sort((a, b) => b.members.length - a.members.length || b.id - a.id).slice(0, 30).map(communityView);
      return reply(res, 200, { mine, joined, recommended });
    }
    if (method === 'POST' && path === '/v1/communities') {
      const input = await json(req, res);
      if (!input) return;
      const name = typeof input.name === 'string' ? input.name.trim() : '';
      const description = typeof input.description === 'string' ? input.description.trim() : '';
      const category = input.category;
      if (name.length < 3 || name.length > 40 || description.length > 300 || !Number.isInteger(category) || category < 0 || category > 5)
        return reply(res, 400, { error: 'invalid community' });
      const result = await change(next => {
        if (next.communities.some(c => c.name.toLowerCase() === name.toLowerCase())) return { code: 409, body: { error: 'name taken' } };
        if (next.communities.filter(c => c.owner === user).length >= 20) return { code: 429, body: { error: 'too many communities' } };
        const community = { id: next.nextCommunity++, name, category, description, owner: user, members: [user], created: Date.now() };
        next.communities.push(community);
        return { code: 200, body: community };
      });
      return reply(res, result.code, result.code === 200 ? communityView(result.body) : result.body);
    }
    if (method === 'GET' && path === '/v1/communities/channels') {
      const community = state.communities.find(c => c.id === Number(url.searchParams.get('id')));
      if (!community) return reply(res, 404, { error: 'not found' });
      if (!community.members.includes(user)) return reply(res, 403, { error: 'members only' });
      return reply(res, 200, { channels: channelsOf(community, user) });
    }
    if (method === 'POST' && path === '/v1/communities/channels') {
      const input = await json(req, res);
      if (!input) return;
      const name = typeof input.name === 'string' ? input.name.trim() : '';
      const password = typeof input.password === 'string' ? input.password : '';
      if (!Number.isInteger(input.id) || name.length < 2 || name.length > 30 || (password && (password.length < 4 || password.length > 64)))
        return reply(res, 400, { error: 'invalid channel' });
      const community = state.communities.find(c => c.id === input.id);
      if (!community) return reply(res, 404, { error: 'not found' });
      if (community.owner !== user) return reply(res, 403, { error: 'owner only' });
      if (state.communityChannels.filter(c => c.community === community.id).length >= 20) return reply(res, 409, { error: 'too many channels' });
      const salt = password ? randomBytes(16).toString('hex') : '';
      const hash = password ? (await scrypt(password, salt, 64)).toString('hex') : '';
      const channel = await change(next => {
        const item = { id: next.nextCommunityChannel++, community: community.id, name, salt, password: hash, unlocked: [], time: Date.now() };
        next.communityChannels.push(item);
        return item;
      });
      return reply(res, 200, channelView(community, channel, user));
    }
    if (method === 'POST' && path === '/v1/communities/channels/unlock') {
      const input = await json(req, res);
      if (!input) return;
      if (!Number.isInteger(input.id) || typeof input.channel !== 'string' || !/^c\d{1,9}$/.test(input.channel)
          || typeof input.password !== 'string' || input.password.length > 64) return reply(res, 400, { error: 'invalid request' });
      if (!allowed('unlock:' + user)) return reply(res, 429, { error: 'too many attempts' });
      const community = state.communities.find(c => c.id === input.id);
      if (!community) return reply(res, 404, { error: 'not found' });
      if (!community.members.includes(user)) return reply(res, 403, { error: 'members only' });
      const channel = customChannel(community, input.channel);
      if (!channel) return reply(res, 404, { error: 'not found' });
      if (channelView(community, channel, user).unlocked) return reply(res, 200, { ok: true });
      const derived = await scrypt(input.password, channel.salt, 64);
      const expected = Buffer.from(channel.password, 'hex');
      if (expected.length !== derived.length || !timingSafeEqual(expected, derived)) return reply(res, 403, { error: 'wrong password' });
      await change(next => {
        const stored = next.communityChannels.find(c => c.id === channel.id);
        if (stored && !stored.unlocked.includes(user)) stored.unlocked.push(user);
      });
      return reply(res, 200, { ok: true });
    }
    // Каналы-чаты сообществ (как у сервера в Discord). Читать и писать — только участникам, приватные — после пароля.
    if ((method === 'GET' || method === 'POST') && path === '/v1/communities/messages') {
      const input = method === 'POST' ? await json(req, res) : {
        id: Number(url.searchParams.get('id')), channel: url.searchParams.get('channel'), after: Number(url.searchParams.get('after') || 0),
      };
      if (!input) return;
      if (!Number.isInteger(input.id) || typeof input.channel !== 'string' || !channelPattern.test(input.channel)) return reply(res, 400, { error: 'invalid request' });
      const community = state.communities.find(c => c.id === input.id);
      if (!community) return reply(res, 404, { error: 'not found' });
      if (!community.members.includes(user)) return reply(res, 403, { error: 'members only' });
      if (input.channel.startsWith('c')) {
        const channel = customChannel(community, input.channel);
        if (!channel) return reply(res, 404, { error: 'not found' });
        if (!channelView(community, channel, user).unlocked) return reply(res, 403, { error: 'locked' });
      }
      if (method === 'GET') {
        const after = Number.isInteger(input.after) && input.after > 0 ? input.after : 0;
        const messages = state.communityMessages.filter(m => m.community === community.id && m.channel === input.channel && m.id > after)
          .slice(-100).map(({ id, author, text, time }) => ({ id, author, text, time }));
        return reply(res, 200, { messages });
      }
      const text = typeof input.text === 'string' ? input.text.trim() : '';
      if (!text || text.length > 2000) return reply(res, 400, { error: 'invalid message' });
      const message = await change(next => {
        const item = { id: next.nextCommunityMessage++, community: community.id, channel: input.channel, author: user, text, time: Date.now() };
        next.communityMessages.push(item);
        // Храним последние 500 сообщений канала, чтобы data.json не разрастался.
        const inChannel = next.communityMessages.filter(m => m.community === item.community && m.channel === item.channel);
        if (inChannel.length > 500) {
          const drop = new Set(inChannel.slice(0, inChannel.length - 500));
          next.communityMessages = next.communityMessages.filter(m => !drop.has(m));
        }
        return item;
      });
      return reply(res, 200, { id: message.id, author: user, text, time: message.time });
    }
    // Публикации в сообществах: писать могут участники, лента — из сообществ, где я участник.
    if (method === 'POST' && path === '/v1/communities/posts') {
      const input = await json(req, res, 600_000);
      if (!input) return;
      const text = typeof input.text === 'string' ? input.text.trim() : '';
      const image = postImage(input.image);
      if (!Number.isInteger(input.id) || image === false || (!text && !image) || text.length > 2000) return reply(res, 400, { error: 'invalid post' });
      const result = await change(next => {
        const community = next.communities.find(c => c.id === input.id);
        if (!community) return { code: 404, body: { error: 'not found' } };
        if (!community.members.includes(user)) return { code: 403, body: { error: 'members only' } };
        const post = { id: next.nextCommunityPost++, community: community.id, author: user, text, time: Date.now(), ...(image ? { image } : {}) };
        next.communityPosts.push(post);
        return { code: 200, body: { ...light(post), communityName: community.name, category: community.category } };
      });
      return reply(res, result.code, result.body);
    }
    // Реакции и комментарии к записям: kind = 'post' (стена) или 'cpost' (сообщество).
    const reactionTypes = ['like', 'dislike', 'love', 'fire', 'laugh', 'wow', 'sad', 'clap', 'party'];
    const canSeeTarget = (kind, id) => {
      if (kind === 'post') {
        const post = state.posts.find(p => p.id === id);
        return Boolean(post && canSee(user, post.author, post.audience));
      }
      if (kind === 'cpost') {
        const post = state.communityPosts.find(p => p.id === id);
        const community = post && state.communities.find(c => c.id === post.community);
        return Boolean(community && community.members.includes(user));
      }
      return false;
    };
    const summary = (kind, id) => {
      const map = state.reactions[`${kind}:${id}`] || {};
      const counts = {};
      for (const value of Object.values(map)) counts[value] = (counts[value] || 0) + 1;
      return { id, counts, mine: map[user] || null, comments: state.comments.filter(c => c.kind === kind && c.target === id).length };
    };
    if (method === 'GET' && path === '/v1/media') {
      const kind = url.searchParams.get('kind');
      const id = Number(url.searchParams.get('id'));
      if (!['post', 'cpost'].includes(kind) || !Number.isInteger(id)) return reply(res, 400, { error: 'invalid request' });
      if (!canSeeTarget(kind, id)) return reply(res, 404, { error: 'not found' });
      const item = (kind === 'post' ? state.posts : state.communityPosts).find(p => p.id === id);
      if (!item || !item.image) return reply(res, 404, { error: 'no image' });
      return reply(res, 200, { image: item.image });
    }
    if (method === 'GET' && path === '/v1/reactions') {
      const kind = url.searchParams.get('kind');
      const ids = (url.searchParams.get('ids') || '').split(',').filter(Boolean).slice(0, 100).map(Number);
      if (!['post', 'cpost'].includes(kind) || ids.some(n => !Number.isInteger(n))) return reply(res, 400, { error: 'invalid request' });
      return reply(res, 200, { items: ids.filter(id => canSeeTarget(kind, id)).map(id => summary(kind, id)) });
    }
    if (method === 'POST' && path === '/v1/reactions') {
      const input = await json(req, res);
      if (!input) return;
      const { kind, id, reaction } = input;
      if (!['post', 'cpost'].includes(kind) || !Number.isInteger(id) || (reaction !== null && !reactionTypes.includes(reaction)))
        return reply(res, 400, { error: 'invalid reaction' });
      if (!canSeeTarget(kind, id)) return reply(res, 404, { error: 'not found' });
      await change(next => {
        const key = `${kind}:${id}`;
        next.reactions[key] ??= {};
        if (reaction === null || next.reactions[key][user] === reaction) delete next.reactions[key][user];
        else next.reactions[key][user] = reaction;
      });
      return reply(res, 200, summary(kind, id));
    }
    if (method === 'GET' && path === '/v1/comments') {
      const kind = url.searchParams.get('kind');
      const id = Number(url.searchParams.get('id'));
      if (!['post', 'cpost'].includes(kind) || !Number.isInteger(id)) return reply(res, 400, { error: 'invalid request' });
      if (!canSeeTarget(kind, id)) return reply(res, 404, { error: 'not found' });
      const comments = state.comments.filter(c => c.kind === kind && c.target === id && !Object.hasOwn(state.banned, c.author))
        .slice(-200).map(c => ({ id: c.id, author: c.author, text: c.text, time: c.time }));
      return reply(res, 200, { comments });
    }
    if (method === 'POST' && path === '/v1/comments') {
      const input = await json(req, res);
      if (!input) return;
      const text = typeof input.text === 'string' ? input.text.trim() : '';
      if (!['post', 'cpost'].includes(input.kind) || !Number.isInteger(input.id) || !text || text.length > 1000)
        return reply(res, 400, { error: 'invalid comment' });
      if (!canSeeTarget(input.kind, input.id)) return reply(res, 404, { error: 'not found' });
      const comment = await change(next => {
        const item = { id: next.nextComment++, kind: input.kind, target: input.id, author: user, text, time: Date.now() };
        next.comments.push(item);
        return item;
      });
      return reply(res, 200, { id: comment.id, author: user, text, time: comment.time });
    }
    if (method === 'GET' && path === '/v1/communities/feed') {
      const mineIds = new Set(state.communities.filter(c => c.members.includes(user)).map(c => c.id));
      const byId = new Map(state.communities.map(c => [c.id, c]));
      // ?id=N — записи одного сообщества (страница сообщества); видят только участники.
      const only = url.searchParams.has('id') ? Number(url.searchParams.get('id')) : null;
      if (only !== null && !Number.isInteger(only)) return reply(res, 400, { error: 'invalid request' });
      if (only !== null && !byId.has(only)) return reply(res, 404, { error: 'not found' });
      if (only !== null && !mineIds.has(only)) return reply(res, 403, { error: 'members only' });
      const posts = state.communityPosts.filter(p => mineIds.has(p.community) && (only === null || p.community === only)).sort((a, b) => b.id - a.id).slice(0, 50)
        .map(p => ({ ...light(p), communityName: byId.get(p.community).name, category: byId.get(p.community).category }));
      return reply(res, 200, { posts });
    }
    if (method === 'POST' && path === '/v1/communities/join') {
      const input = await json(req, res);
      if (!input) return;
      if (!Number.isInteger(input.id) || typeof input.join !== 'boolean') return reply(res, 400, { error: 'invalid request' });
      const result = await change(next => {
        const community = next.communities.find(c => c.id === input.id);
        if (!community) return { code: 404, body: { error: 'not found' } };
        if (community.owner === user && !input.join) return { code: 409, body: { error: 'owner cannot leave' } };
        community.members = community.members.filter(n => n !== user);
        if (input.join) community.members.push(user);
        return { code: 200, body: community };
      });
      return reply(res, result.code, result.code === 200 ? communityView(result.body) : result.body);
    }
    if (method === 'GET' && path === '/v1/friends') {
      const all = new Set([...Object.keys(state.follows[user] || {})]);
      for (const [a, targets] of Object.entries(state.follows)) if (targets[user]) all.add(a);
      const people = [...all].filter(n => Object.hasOwn(state.users, n)).map(n => person(user, n))
        .sort((a, b) => b.pulse - a.pulse || a.name.localeCompare(b.name));
      return reply(res, 200, { people, ...counts(user) });
    }
    if (method === 'POST' && path === '/v1/follow') {
      const input = await json(req, res);
      if (!input) return;
      const target = normalized(input.name);
      if (!Object.hasOwn(state.users, target) || target === user || typeof input.follow !== 'boolean') return reply(res, 400, { error: 'invalid request' });
      await change(next => {
        next.follows[user] ??= {};
        if (input.follow) next.follows[user][target] = Date.now();
        else delete next.follows[user][target];
      });
      return reply(res, 200, person(user, target));
    }
    if (method === 'GET' && path === '/v1/profile') {
      const name = normalized(url.searchParams.get('name') || user);
      if (!Object.hasOwn(state.users, name) || Object.hasOwn(state.banned, name)) return reply(res, 404, { error: 'not found' });
      const profile = state.profiles[name] || {};
      const story = liveStory(name);
      return reply(res, 200, {
        ...person(user, name), avatar: profile.avatar || '', cover: profile.cover || '', ...counts(name),
        story: Boolean(story && canSee(user, name, story.audience)),
      });
    }
    if (method === 'POST' && path === '/v1/profile') {
      const input = await json(req, res, 600_000);
      if (!input) return;
      const update = {};
      if (input.displayName !== undefined) {
        if (typeof input.displayName !== 'string' || input.displayName.trim().length > 60) return reply(res, 400, { error: 'invalid name' });
        update.displayName = input.displayName.trim();
      }
      for (const [field, limit] of [['avatar', 120_000], ['cover', 400_000]]) {
        if (input[field] === undefined) continue;
        if (typeof input[field] !== 'string' || input[field].length > limit || !base64Pattern.test(input[field])) return reply(res, 400, { error: 'invalid image' });
        update[field] = input[field];
      }
      await change(next => { next.profiles[user] = { ...(next.profiles[user] || {}), ...update }; });
      return reply(res, 200, { ok: true });
    }
    if (method === 'POST' && path === '/v1/posts') {
      const input = await json(req, res, 600_000);
      if (!input) return;
      const text = typeof input.text === 'string' ? input.text.trim() : '';
      const audience = input.audience || 'all';
      const image = postImage(input.image);
      if (image === false || (!text && !image) || text.length > 2000 || !audiences.includes(audience)) return reply(res, 400, { error: 'invalid post' });
      const post = await change(next => {
        const item = { id: next.nextPost++, author: user, text, audience, time: Date.now(), ...(image ? { image } : {}) };
        next.posts.push(item);
        return item;
      });
      return reply(res, 200, light(post));
    }
    if (method === 'POST' && path === '/v1/posts/delete') {
      const input = await json(req, res);
      if (!input) return;
      const removed = await change(next => {
        const index = next.posts.findIndex(p => p.id === input.id && p.author === user);
        if (index < 0) return false;
        next.posts.splice(index, 1);
        return true;
      });
      return removed ? reply(res, 200, { ok: true }) : reply(res, 404, { error: 'not found' });
    }
    if (method === 'GET' && path === '/v1/posts') {
      const name = normalized(url.searchParams.get('name') || user);
      const posts = state.posts.filter(p => p.author === name && canSee(user, name, p.audience)).slice(-100).reverse().map(light);
      return reply(res, 200, { posts });
    }
    if (method === 'GET' && path === '/v1/feed') {
      const posts = state.posts.filter(p => !Object.hasOwn(state.banned, p.author)
        && (p.author === user || follows(user, p.author)) && canSee(user, p.author, p.audience)).slice(-100).reverse()
        .map(p => ({ ...light(p), level: relation(user, p.author).level }));
      return reply(res, 200, { posts });
    }
    if (method === 'POST' && path === '/v1/stories') {
      const input = await json(req, res, 600_000);
      if (!input) return;
      const audience = input.audience || 'all';
      if (typeof input.image !== 'string' || !input.image || input.image.length > 500_000 || !base64Pattern.test(input.image) || !audiences.includes(audience))
        return reply(res, 400, { error: 'invalid story' });
      await change(next => { next.stories[user] = { image: input.image, audience, time: Date.now() }; });
      return reply(res, 200, { ok: true });
    }
    if (method === 'POST' && path === '/v1/stories/delete') {
      await change(next => { delete next.stories[user]; });
      return reply(res, 200, { ok: true });
    }
    if (method === 'GET' && path === '/v1/stories') {
      const stories = Object.keys(state.stories).filter(name => (name === user || follows(user, name)) && !Object.hasOwn(state.banned, name))
        .map(name => [name, liveStory(name)]).filter(([name, story]) => story && canSee(user, name, story.audience))
        .map(([name, story]) => ({ ...person(user, name), time: story.time, audience: story.audience }))
        .sort((a, b) => (b.name === user) - (a.name === user) || b.pulse - a.pulse || b.time - a.time);
      return reply(res, 200, { stories });
    }
    if (method === 'GET' && path === '/v1/story') {
      const name = normalized(url.searchParams.get('name') || '');
      const story = liveStory(name);
      if (!story || !canSee(user, name, story.audience)) return reply(res, 404, { error: 'not found' });
      return reply(res, 200, { name, image: story.image, time: story.time, audience: story.audience });
    }
    return null;
  }
  function removeMessage(next, from, id) {
    const index = next.messages.findIndex(m => m.from === from && m.id === id);
    if (index < 0) return false;
    const [message] = next.messages.splice(index, 1);
    next.removed.push({ rseq: next.nextRemoval++, from, id, to: message.to });
    return true;
  }
  function ban(next, name) {
    next.banned[name] = Date.now();
    for (const [key, value] of Object.entries(next.sessions)) if (value.user === name) delete next.sessions[key];
  }
  const ranks = { user: 0, admin: 1, superadmin: 2, owner: 3 };
  const roleOf = name => state.roles[name] || 'user';
  /** Кто выполняет действие: владелец сервера (ключ) или пользователь с ролью admin/superadmin. */
  function actor(req) {
    if (isAdmin(req)) return { name: null, role: 'owner' };
    const name = session(req);
    if (!name || Object.hasOwn(state.banned, name)) return null;
    const role = roleOf(name);
    return ranks[role] >= ranks.admin ? { name, role } : null;
  }
  // Действовать можно только над теми, кто ниже по роли. Владелец (ключ) может всё.
  const canTouch = (who, target) => who.role === 'owner' || (ranks[who.role] > ranks[roleOf(target)] && who.name !== target);
  async function admin(req, res, url) {
    const who = actor(req);
    if (!who) {
      if (!allowed('admin:' + clientIp(req))) return reply(res, 429, { error: 'too many attempts' });
      return reply(res, 401, { error: 'admin access required' });
    }
    const now = Date.now();
    if (req.method === 'GET' && url.pathname === '/v1/admin/me') return reply(res, 200, { name: who.name, role: who.role });
    if (req.method === 'POST' && url.pathname === '/v1/admin/roles') {
      const input = await json(req, res);
      if (!input) return;
      const name = normalized(input.name);
      const role = input.role;
      if (!Object.hasOwn(state.users, name) || !['user', 'admin', 'superadmin'].includes(role)) return reply(res, 400, { error: 'invalid request' });
      // Главный админ назначает и снимает обычных админов; главных назначает только владелец сервера.
      const allowedChange = who.role === 'owner' || (who.role === 'superadmin' && role !== 'superadmin' && roleOf(name) !== 'superadmin' && name !== who.name);
      if (!allowedChange) return reply(res, 403, { error: 'not allowed' });
      await change(next => {
        if (role === 'user') delete next.roles[name];
        else next.roles[name] = role;
        if (role !== 'user') delete next.banned[name];
      });
      return reply(res, 200, { ok: true });
    }
    if (req.method === 'GET' && url.pathname === '/v1/admin/stats') {
      const recent = state.messages.filter(m => now - m.time < day);
      return reply(res, 200, {
        users: Object.keys(state.users).length,
        banned: Object.keys(state.banned).length,
        sessions: Object.values(state.sessions).filter(s => s.expires > now).length,
        messages: state.messages.length,
        messagesToday: recent.length,
        activeToday: new Set(recent.map(m => m.from)).size,
        openReports: state.reports.filter(r => r.status === 'open').length,
      });
    }
    if (req.method === 'GET' && url.pathname === '/v1/admin/users') {
      const query = normalized(url.searchParams.get('q') || '');
      const activity = new Map();
      for (const m of state.messages) {
        const entry = activity.get(m.from) || { messages: 0, lastActive: 0 };
        entry.messages++;
        entry.lastActive = Math.max(entry.lastActive, m.time);
        activity.set(m.from, entry);
      }
      const users = Object.keys(state.users).filter(name => name.includes(query)).map(name => ({
        name, role: roleOf(name), banned: Object.hasOwn(state.banned, name), ...(activity.get(name) || { messages: 0, lastActive: 0 }),
      })).sort((a, b) => b.lastActive - a.lastActive || a.name.localeCompare(b.name)).slice(0, 200);
      return reply(res, 200, { users });
    }
    if (req.method === 'POST' && url.pathname === '/v1/admin/users') {
      const input = await json(req, res);
      if (!input) return;
      const name = normalized(input.name);
      if (!Object.hasOwn(state.users, name) || !['ban', 'unban', 'logout'].includes(input.action)) return reply(res, 400, { error: 'invalid request' });
      if (!canTouch(who, name)) return reply(res, 403, { error: 'not allowed' });
      await change(next => {
        if (input.action === 'ban') ban(next, name);
        else if (input.action === 'unban') delete next.banned[name];
        else for (const [key, value] of Object.entries(next.sessions)) if (value.user === name) delete next.sessions[key];
      });
      return reply(res, 200, { ok: true });
    }
    if (req.method === 'GET' && url.pathname === '/v1/admin/reports') {
      const all = url.searchParams.get('status') === 'all';
      const reports = state.reports.filter(r => all || r.status === 'open').slice(-200).reverse();
      return reply(res, 200, { reports });
    }
    if (req.method === 'POST' && url.pathname === '/v1/admin/reports') {
      const input = await json(req, res);
      if (!input) return;
      if (!['dismiss', 'delete', 'ban', 'delete_ban'].includes(input.action)) return reply(res, 400, { error: 'invalid request' });
      const pending = state.reports.find(r => r.id === input.id);
      if (pending && input.action !== 'dismiss' && !canTouch(who, pending.target)) return reply(res, 403, { error: 'not allowed' });
      const found = await change(next => {
        const report = next.reports.find(r => r.id === input.id);
        if (!report) return false;
        if (input.action === 'delete' || input.action === 'delete_ban') {
          if (report.messageId) removeMessage(next, report.target, report.messageId);
        }
        if (input.action === 'ban' || input.action === 'delete_ban') ban(next, report.target);
        report.status = input.action === 'dismiss' ? 'dismissed' : 'resolved';
        report.resolved = Date.now();
        return true;
      });
      return found ? reply(res, 200, { ok: true }) : reply(res, 404, { error: 'report not found' });
    }
    return reply(res, 404, { error: 'not found' });
  }
  async function issue(user) {
    const token = randomBytes(32).toString('hex');
    await change(next => {
      for (const [key, value] of Object.entries(next.sessions)) if (value.expires <= Date.now()) delete next.sessions[key];
      next.sessions[hash(token)] = { user, expires: Date.now() + sessionLifetime };
    });
    return token;
  }
  if (createdAdminToken) await change(() => {});
  const server = http.createServer(async (req, res) => {
    try {
      const url = new URL(req.url, 'http://localhost');
      if (req.method === 'GET' && url.pathname === '/health') return reply(res, 200, { ok: true });
      if (url.pathname.startsWith('/v1/admin/')) return await admin(req, res, url);
      if (req.method === 'POST' && ['/v1/register', '/v1/login'].includes(url.pathname)) {
        if (!allowed(clientIp(req))) return reply(res, 429, { error: 'too many attempts' });
        let input;
        try { input = await body(req); } catch { return reply(res, 400, { error: 'invalid request' }); }
        if (!input || typeof input !== 'object' || Array.isArray(input)) return reply(res, 400, { error: 'invalid request' });
        const user = normalized(input.username);
        const password = input.password;
        if (!validUser(user) || typeof password !== 'string' || password.length < 10 || password.length > 128)
          return reply(res, 400, { error: 'invalid credentials' });
        if (url.pathname === '/v1/register') {
          const salt = randomBytes(16).toString('hex');
          const derived = (await scrypt(password, salt, 64)).toString('hex');
          const created = await change(next => {
            if (Object.hasOwn(next.users, user)) return false;
            next.users[user] = { salt, password: derived };
            return true;
          });
          if (!created) return reply(res, 409, { error: 'username unavailable' });
        } else {
          if (Object.hasOwn(state.banned, user)) return reply(res, 403, { error: 'account banned' });
          const record = Object.hasOwn(state.users, user) ? state.users[user] : null;
          const derived = await scrypt(password, record?.salt || '00000000000000000000000000000000', 64);
          const expected = record ? Buffer.from(record.password, 'hex') : Buffer.alloc(64);
          if (!record || expected.length !== derived.length || !timingSafeEqual(expected, derived))
            return reply(res, 401, { error: 'invalid credentials' });
        }
        return reply(res, 200, { username: user, token: await issue(user) });
      }
      const user = session(req);
      if (!user) return reply(res, 401, { error: 'authentication required' });
      if (Object.hasOwn(state.banned, user)) return reply(res, 403, { error: 'account banned' });
      if (req.method === 'GET' && url.pathname === '/v1/messages') {
        const afterText = url.searchParams.get('after') || '0';
        const removedText = url.searchParams.get('removed') || '0';
        if (!/^\d{1,15}$/.test(afterText) || !/^\d{1,15}$/.test(removedText)) return reply(res, 400, { error: 'invalid cursor' });
        const after = Number(afterText);
        const removedAfter = Number(removedText);
        const messages = state.messages.filter(m => m.sequence > after && (m.from === user || m.to === user)).slice(0, 100);
        const removed = state.removed.filter(r => r.rseq > removedAfter && (r.from === user || r.to === user)).slice(0, 200)
          .map(({ rseq, from, id }) => ({ rseq, from, id }));
        return reply(res, 200, { messages, removed });
      }
      if (await social(req, res, url, user) !== null) return;
      if (req.method === 'POST' && url.pathname === '/v1/reports') {
        const input = await json(req, res);
        if (!input) return;
        const target = normalized(input.to);
        const reason = typeof input.reason === 'string' ? input.reason.trim() : '';
        const messageId = input.id === undefined || input.id === null ? null : input.id;
        if (!Object.hasOwn(state.users, target) || target === user || !reason || reason.length > reportReasons
            || (messageId !== null && (typeof messageId !== 'string' || !idPattern.test(messageId))))
          return reply(res, 400, { error: 'invalid report' });
        const result = await change(next => {
          if (next.reports.filter(r => r.reporter === user && r.status === 'open').length >= 50) return 429;
          let text = '';
          if (messageId !== null) {
            const message = next.messages.find(m => m.from === target && m.to === user && m.id === messageId);
            if (!message) return 404;
            text = message.text;
            // Зашифрованное сообщение сервер прочитать не может — текст присылает сам заявитель.
            if (text.startsWith('e2e1:')) {
              text = typeof input.text === 'string' && input.text.trim()
                ? '[расшифровано заявителем] ' + input.text.trim().slice(0, 2000) : '[зашифровано]';
            }
          }
          next.reports.push({ id: next.nextReport++, reporter: user, target, messageId, text, reason, time: Date.now(), status: 'open' });
          return 200;
        });
        return result === 200 ? reply(res, 200, { ok: true }) : reply(res, result, { error: 'report rejected' });
      }
      const voice = req.method === 'POST' && url.pathname === '/v1/voice';
      if (req.method === 'POST' && (url.pathname === '/v1/messages' || voice)) {
        let input;
        try { input = await body(req, voice ? 100_000 : 16_384); } catch { return reply(res, 400, { error: 'invalid request' }); }
        if (!input || typeof input !== 'object' || Array.isArray(input)) return reply(res, 400, { error: 'invalid request' });
        const to = normalized(input.to);
        const audio = voice ? validAudio(input.audio) : '';
        if ((voice && !audio) || !validUser(to) || to === user || typeof input.id !== 'string' || !idPattern.test(input.id)
            || typeof input.text !== 'string' || !input.text.trim()
            || input.text.length > (input.text.startsWith('e2e1:') ? 12000 : 2000))
          return reply(res, 400, { error: 'invalid message' });
        const result = await change(next => {
          if (!Object.hasOwn(next.users, to)) return { code: 404, body: { error: 'recipient not found' } };
          if (Object.hasOwn(next.banned, to)) return { code: 404, body: { error: 'recipient not found' } };
          const existing = next.messages.find(m => m.from === user && m.id === input.id);
          if (existing) return existing.to === to && existing.text === input.text && (existing.audio || '') === audio
            ? { code: 200, body: existing } : { code: 409, body: { error: 'message id already used' } };
          const message = { sequence: next.nextSequence++, id: input.id, from: user, to, text: input.text, time: Date.now() };
          if (audio) message.audio = audio;
          next.messages.push(message);
          return { code: 200, body: message };
        });
        return reply(res, result.code, result.body);
      }
      // ICE-серверы для звонков: свой TURN (coturn на этом же VPS, временный логин на сутки) + публичный STUN.
      // Без TURN звонок через мобильный интернет (CGNAT) часто не соединяется.
      if (req.method === 'GET' && url.pathname === '/v1/turn') {
        const iceServers = [{ urls: ['stun:stun.l.google.com:19302'] }];
        if (turnSecret && turnHost) {
          const username = `${Math.floor(Date.now() / 1000) + 86_400}:${user}`;
          const credential = createHmac('sha1', turnSecret).update(username).digest('base64');
          iceServers.unshift({ urls: [`stun:${turnHost}:3478`, `turn:${turnHost}:3478?transport=udp`, `turn:${turnHost}:3478?transport=tcp`], username, credential });
        }
        return reply(res, 200, { iceServers });
      }
      // Звонки: обмен WebRTC offer/answer, как CallSessions на телефоне. Только в памяти — звонок живёт минуты.
      if (url.pathname === '/v1/calls') {
        const now = pruneCalls();
        if (req.method === 'GET') {
          const items = [];
          for (const call of calls.values()) {
            if (call.from !== user && call.to !== user) continue;
            if (call.from === user) call.callerSeen = now; else call.calleeSeen = now;
            items.push(callView(call));
          }
          return reply(res, 200, { calls: items });
        }
        if (req.method !== 'POST') return reply(res, 404, { error: 'not found' });
        const input = await json(req, res, 64_000); // SDP видеозвонка с ICE-кандидатами заметно длиннее аудио
        if (!input) return;
        const id = typeof input.id === 'string' ? input.id : '';
        if (!/^[a-f0-9-]{36}$/.test(id)) return reply(res, 400, { error: 'invalid call' });
        const sdp = typeof input.sdp === 'string' && input.sdp.startsWith('v=0') && input.sdp.length <= 48_000 ? input.sdp : null;
        let call = calls.get(id);
        if (input.action === 'offer') {
          const to = normalized(input.to);
          if (!validUser(to) || to === user || !sdp) return reply(res, 400, { error: 'invalid call' });
          if (call && call.from === user && call.to === to && call.offer === sdp) return reply(res, 200, callView(call));
          if (!Object.hasOwn(state.users, to) || Object.hasOwn(state.banned, to)) return reply(res, 404, { error: 'recipient not found' });
          const busy = [...calls.values()].some(c => live(c) && [c.from, c.to].some(n => n === user || n === to));
          if (call || busy || calls.size >= 512) return reply(res, 409, { error: 'busy' });
          call = { id, from: user, to, offer: sdp, answer: '', reason: '', state: 'ringing', changed: now, callerSeen: now, calleeSeen: now };
          calls.set(id, call);
          return reply(res, 200, callView(call));
        }
        if (!call || (call.from !== user && call.to !== user)) return reply(res, 404, { error: 'call not found' });
        if (input.action === 'answer' && call.to === user) {
          if (!sdp) return reply(res, 400, { error: 'invalid call' });
          if (call.state === 'answered' && call.answer === sdp) return reply(res, 200, callView(call));
          if (call.state !== 'ringing') return reply(res, 409, { error: 'call not ringing' });
          call.state = 'answered';
          call.answer = sdp;
          call.calleeSeen = now;
        } else if (input.action === 'end') {
          if (!live(call)) return reply(res, 200, callView(call));
          if (input.reason === 'unavailable' || (input.reason === 'declined' && call.state === 'ringing' && call.to === user)) call.reason = input.reason;
          call.state = 'ended';
        } else {
          return reply(res, 400, { error: 'invalid call' });
        }
        call.changed = now;
        return reply(res, 200, callView(call));
      }
      return reply(res, 404, { error: 'not found' });
    } catch {
      if (!res.headersSent) reply(res, 500, { error: 'server error' });
      else res.end();
    }
  });
  server.createdAdminToken = createdAdminToken;
  return server;
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  const file = resolve(process.env.PULSE_DATA || 'data.json');
  const port = Number(process.env.PORT || 3000);
  const server = await createServer({ file, adminToken: process.env.PULSE_ADMIN_TOKEN || undefined });
  if (server.createdAdminToken) {
    console.log(`Ключ администратора (сохраните, больше не покажется): ${server.createdAdminToken}`);
  }
  server.listen(port, '127.0.0.1', () => console.log(`Pulse server listening on 127.0.0.1:${port}`));
}
