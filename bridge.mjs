// TheSpearMace's Donutmod - TikTok LIVE bridge (started automatically by the mod).
// usage: node bridge.mjs <tiktok_username> <port>
// It prints status lines that start with "DONUTHUD:" and forwards events to the mod on 127.0.0.1.

import { TikTokLiveConnection, WebcastEvent, ControlEvent } from 'tiktok-live-connector';

const username = (process.argv[2] || '').replace(/^@/, '');
const port = process.argv[3] || '8765';
const url = `http://127.0.0.1:${port}/chat`;

// one line per message (the library's errors contain line breaks)
const say = (kind, text = '') => console.log(`DONUTHUD:${kind} ${String(text).replace(/\s+/g, ' ')}`.trim());

if (!username) {
	say('ERROR', 'no username given');
	process.exit(2);
}

async function post(payload) {
	try {
		await fetch(url, {
			method: 'POST',
			// the mod only accepts requests with this header (a web page cannot add it)
			headers: { 'Content-Type': 'application/json', 'X-DonutHUD': '1' },
			body: JSON.stringify(payload),
		});
	} catch (e) {
		say('ERROR', `cannot reach the mod on ${url}`);
	}
}

let likeBuffer = 0;
let likeUser = '';
setInterval(() => {
	if (likeBuffer > 0) {
		post({ type: 'like', user: likeUser, count: likeBuffer });
		likeBuffer = 0;
	}
}, 2000);

let retryTimer = null;
function retry(seconds, reason) {
	if (retryTimer) return;
	say('RETRY', `${reason} - retrying in ${seconds}s`);
	retryTimer = setTimeout(() => {
		retryTimer = null;
		connect();
	}, seconds * 1000);
}

async function connect() {
	say('CONNECTING', `@${username}`);
	const connection = new TikTokLiveConnection(username);
	const name = (d) => d.user?.uniqueId ?? d.user?.nickname ?? 'unknown';

	connection.on(WebcastEvent.CHAT, (d) => post({ type: 'chat', user: name(d), comment: d.comment }));
	connection.on(WebcastEvent.GIFT, (d) => {
		const gift = d.giftDetails?.giftName ?? d.extendedGiftInfo?.name ?? `gift ${d.giftId}`;
		// streak gifts fire many events; only report when the streak is over
		if (d.giftDetails?.giftType === 1 && !d.repeatEnd) return;
		post({ type: 'gift', user: name(d), gift, count: d.repeatCount ?? 1 });
	});
	connection.on(WebcastEvent.FOLLOW, (d) => post({ type: 'follow', user: name(d) }));
	connection.on(WebcastEvent.SHARE, (d) => post({ type: 'share', user: name(d) }));
	connection.on(WebcastEvent.LIKE, (d) => {
		likeUser = name(d);
		likeBuffer += d.count ?? 1;
	});
	connection.on(WebcastEvent.ROOM_USER, (d) => post({ type: 'viewers', count: d.viewerCount ?? 0 }));
	connection.on(ControlEvent.DISCONNECTED, () => retry(10, 'disconnected'));
	connection.on(ControlEvent.ERROR, (err) => say('WARN', err?.message ?? String(err)));

	try {
		const state = await connection.connect();
		// only now is the connection real
		say('CONNECTED', `room ${state.roomId}`);
	} catch (err) {
		retry(15, `could not connect (${err?.message ?? err}) - are you live?`);
	}
}

connect();
