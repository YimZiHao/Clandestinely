#!/usr/bin/env node
// Ask CuacaUM (M3b): update today's campus notes that the AI reads (Firestore ai_context/campus_notes).
//
//   npm run notes -- campus_notes.txt     upload the text in that file as today's notes
//   npm run notes -- --show               print the notes the app is reading now
//   npm run notes -- --clear              remove the notes (the AI then answers from weather + hazards only)
//
// Needs the service account key, same as `npm run seed` (see docs/firestore_setup.md):
//   Windows PowerShell:  $env:GOOGLE_APPLICATION_CREDENTIALS=".\service-account.json"; npm run notes -- campus_notes.txt
//
// The app ignores notes older than 36 hours, so update them once a day (or clear them).
// Keep them short and factual: events, closures, works, flood spots. No names or phone numbers.

const fs = require('fs');
const path = require('path');

const MAX_CHARS = 1500;

function databaseId() {
  try {
    const config = JSON.parse(fs.readFileSync(path.join(__dirname, 'firebase.json'), 'utf8'));
    return (config.firestore && config.firestore.database) || '(default)';
  } catch (e) {
    return '(default)';
  }
}

/** Returns a problem with the notes text, or null if it can be uploaded. */
function checkNotes(text) {
  if (!text || !text.trim()) return 'the file is empty';
  if (text.trim().length > MAX_CHARS) return `the notes are ${text.trim().length} characters; keep them under ${MAX_CHARS}`;
  if (/https?:\/\/|www\./i.test(text)) return 'remove links: the AI is told never to give links';
  if (/\+?\d(?:[\s-]?\d){6,}/.test(text.replace(/999/g, ''))) return 'remove phone numbers: the AI is told never to give them';
  return null;
}

async function main(argv = process.argv.slice(2)) {
  const { initializeApp, applicationDefault } = require('firebase-admin/app');
  const { getFirestore, FieldValue } = require('firebase-admin/firestore');
  initializeApp({ credential: applicationDefault() });
  const id = databaseId();
  const db = id === '(default)' ? getFirestore() : getFirestore(id);
  const ref = db.collection('ai_context').doc('campus_notes');

  if (argv.includes('--show')) {
    const snap = await ref.get();
    if (!snap.exists) return console.log('No campus notes yet.');
    const d = snap.data();
    console.log(`Updated ${d.updatedAt ? d.updatedAt.toDate().toString() : '(unknown)'}:\n\n${d.text}`);
    return;
  }
  if (argv.includes('--clear')) {
    await ref.delete();
    return console.log('Campus notes removed.');
  }

  const file = argv.find((a) => !a.startsWith('--'));
  if (!file) {
    console.error('Give the notes file, e.g.  npm run notes -- campus_notes.txt');
    process.exit(1);
  }
  const text = fs.readFileSync(file, 'utf8').replace(/\r\n/g, '\n');
  const problem = checkNotes(text);
  if (problem) {
    console.error(`Not uploaded: ${problem}.`);
    process.exit(1);
  }
  await ref.set({ text: text.trim(), updatedAt: FieldValue.serverTimestamp() });
  console.log(`Campus notes updated in database "${id}" (${text.trim().length} characters).`);
}

if (require.main === module) {
  main().catch((e) => {
    console.error(e.message || e);
    process.exit(1);
  });
}

module.exports = { checkNotes, MAX_CHARS };