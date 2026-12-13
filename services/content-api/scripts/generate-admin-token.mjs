#!/usr/bin/env node
import { randomBytes } from 'node:crypto';

// Run locally on a trusted device. The secret is printed once and is never
// written to a file, repository, log, or remote service by this script.
const token = randomBytes(48).toString('base64url');
process.stdout.write(token + '\n');
