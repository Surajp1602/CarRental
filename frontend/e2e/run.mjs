// End-to-end test: the real Java backend, the built site and a real browser.
// Run `./mvnw package` in the project folder and `npm run build` here first, then `npm run e2e`.
import { spawn, spawnSync } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import { mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { createRequire } from 'node:module';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { chromium } from 'playwright';

const API_PORT = 18080;
const SITE = 'http://localhost:4199';
const PHONE = '+91 98765 43210';
const root = fileURLToPath(new URL('../../', import.meta.url));
const frontend = join(root, 'frontend');
const folder = mkdtempSync(join(tmpdir(), 'overhill-e2e-'));
const password = randomBytes(12).toString('hex'); // a new one each run, never written down
const axe = readFileSync(createRequire(import.meta.url).resolve('axe-core/axe.min.js'), 'utf8');

const programs = [];
const start = (command, args, options) => {
  const program = spawn(command, args, { stdio: 'ignore', ...options });
  programs.push(program);
  return program;
};
/** On Windows `java` may be a launcher that starts the real program, so the whole process tree must stop. */
const stop = (program) => new Promise((done) => {
  if (program.exitCode !== null || program.signalCode !== null) return done();
  program.once('exit', done);
  if (process.platform === 'win32') spawnSync('taskkill', ['/PID', program.pid, '/T', '/F']);
  else program.kill();
});
const waitFor = async (url) => {
  for (let i = 0; i < 120; i++) {
    if (await fetch(url).then((r) => r.ok, () => false)) return;
    await new Promise((done) => setTimeout(done, 250));
  }
  throw new Error(`${url} did not start`);
};

let failures = 0;
const check = async (name, action) => {
  try {
    await action();
    console.log(`PASS  ${name}`);
  } catch (error) {
    failures++;
    console.log(`FAIL  ${name}\n      ${error.message.split('\n').slice(0, 6).join('\n      ')}`);
  }
};
const expect = (actual, wanted) => {
  if (actual !== wanted) throw new Error(`expected ${JSON.stringify(wanted)} but got ${JSON.stringify(actual)}`);
};

let browser;
try {
  const backend = start('java', ['-jar', join(root, 'target/car-rental.jar'), 'web', `--server.port=${API_PORT}`,
    `--carrental.database=${join(folder, 'test.db')}`], { env: { ...process.env, ADMIN_PASSWORD: password } });
  start(process.execPath, [join(frontend, 'node_modules/vite/bin/vite.js'), 'preview', '--port', '4199', '--strictPort'],
    { cwd: frontend, env: { ...process.env, API_URL: `http://127.0.0.1:${API_PORT}` } });
  await waitFor(`${SITE}/api/cars`);

  browser = await chromium.launch({ channel: 'chrome' }).catch(() => chromium.launch());
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 } });
  page.setDefaultTimeout(6000);
  const see = (text) => page.getByText(text).first().waitFor();
  const button = (name) => page.getByRole('button', { name });
  const accessible = async () => {
    await page.evaluate(axe);
    const found = await page.evaluate(async () => (await window.axe.run()).violations.map((v) => `${v.id}: ${v.nodes[0].target}`));
    expect(found.join('; '), '');
  };
  const isoDate = (days) => page.evaluate((n) => {
    const d = new Date();
    d.setDate(d.getDate() + n);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }, days);
  const fillBooking = async (name) => {
    await page.getByLabel('Name').fill(name);
    await page.getByLabel('Phone number').fill(PHONE);
    await button('Review booking').click();
    await button('Confirm booking').click();
  };

  await page.goto(SITE);
  await check('the road passes each of the three free cars', async () => {
    await see('See 3 free cars');
    expect(await page.locator('.stop').count(), 3);
  });
  await check('landing page is accessible', accessible);

  await check('a car can be booked with the keyboard only', async () => {
    await page.getByRole('link', { name: 'Book Honda Accord' }).focus();
    await page.keyboard.press('Enter');
    await see('$210.00');
    await page.getByRole('radio', { name: /Honda Accord/ }).focus();
    await page.keyboard.press('Tab');
    await page.keyboard.type('Test Person');
    await page.keyboard.press('Tab');
    await page.keyboard.type(PHONE);
    await page.keyboard.press('Enter');
    await see('Check and confirm');
    await page.keyboard.press('Tab');
    await page.keyboard.press('Enter');
    await see('You’re booked');
  });
  await check('confirmation screen is accessible', accessible);

  await check('rented car leaves the car list', async () => {
    await page.goto(`${SITE}/cars`);
    await see('2 cars free for 3 days');
    expect(await page.getByText('Honda Accord').count(), 0);
  });
  await check('search by brand, then clear an empty search', async () => {
    await page.getByLabel('Brand').fill('toy');
    await see('1 car free for 3 days');
    await page.getByLabel('Brand').fill('nothing');
    await see('No cars match');
    await accessible();
    await button('Clear brand and price').click();
    await see('2 cars free for 3 days');
  });
  await check('booking a rented car explains why it cannot be booked', async () => {
    await page.goto(`${SITE}/book?car=C002`);
    await see('isn’t free for those dates');
    expect(await button('Review booking').isDisabled(), true);
    await accessible();
  });

  await check('returning with the wrong phone number shows an error', async () => {
    await page.goto(`${SITE}/return`);
    const form = page.locator('#return');
    await form.getByLabel('Car ID').fill('C002');
    await form.getByLabel('Phone number').fill('1112223333');
    await form.getByRole('button').click();
    await form.getByRole('alert').waitFor();
    await accessible();
  });
  await check('the rented car can be returned, with no late fee', async () => {
    const form = page.locator('#return');
    await form.getByLabel('Phone number').fill(PHONE);
    await form.getByRole('button').click();
    await see('Car returned');
    await see('$0.00');
  });
  await check('the returned car is back on the road', async () => {
    await page.goto(SITE);
    await see('See 3 free cars');
  });

  const start10 = await isoDate(10);
  const end12 = await isoDate(12);
  await check('a future booking removes the car only for those dates', async () => {
    await page.goto(`${SITE}/book?car=C001&start=${start10}&end=${end12}`);
    await see('$120.00');
    await fillBooking('Test Person');
    await see('You’re booked');
    await page.goto(SITE);
    await see('See 3 free cars');
    await page.getByLabel('Pick up').fill(start10);
    await see('See 2 free cars');
    expect(await page.locator('.stop').count(), 2);
    await accessible();
  });
  await check('the future booking can be cancelled', async () => {
    await page.goto(`${SITE}/return#cancel`);
    const form = page.locator('#cancel');
    await form.getByLabel('Car ID').fill('C001');
    await form.getByLabel('Phone number').fill(PHONE);
    await form.getByLabel('Pick-up date').fill(start10);
    await form.getByRole('button').click();
    await see('Booking cancelled');
  });

  await check('two people cannot book the same car', async () => {
    const other = await browser.newPage();
    for (const p of [page, other]) {
      await p.goto(`${SITE}/book?car=C003`);
      await p.getByLabel('Name').fill('Test Person');
      await p.getByLabel('Phone number').fill(PHONE);
      await p.getByRole('button', { name: 'Review booking' }).click();
    }
    await other.getByRole('button', { name: 'Confirm booking' }).click();
    await other.getByText('You’re booked').waitFor();
    await button('Confirm booking').click();
    await page.getByRole('alert').waitFor();
    expect(await page.getByLabel('Name').inputValue(), 'Test Person'); // nothing typed is lost
    await other.close();
  });

  await check('admin needs the right password', async () => {
    await page.goto(`${SITE}/admin`);
    await page.getByLabel('Password').fill('wrong');
    await accessible();
    await button('Log in').click();
    await page.getByRole('alert').waitFor();
    await page.getByLabel('Password').fill(password);
    await button('Log in').click();
    await see('Rental history');
  });
  await check('history shows the returned, cancelled and current rentals', async () => {
    await see(/^Returned /);
    await see(/^Cancelled /);
    await see('Out now');
    await accessible();
  });
  await check('admin can add a car, and a used ID is refused', async () => {
    const add = async () => {
      await page.getByLabel('Car ID').fill('T900');
      await page.getByLabel('Brand').fill('Test');
      await page.getByLabel('Model').fill('Car');
      await page.getByLabel('Rate per day ($)').fill('45.50');
      await button('Add car').click();
    };
    await add();
    await see('T900 was added.');
    await see('$45.50');
    await add();
    await page.getByRole('alert').waitFor();
  });
  await check('admin can remove a free car but not a rented one', async () => {
    await button('Remove Test Car').click();
    await button('Remove for good Test Car').click();
    await button('Remove Test Car').waitFor({ state: 'detached' });
    await button('Remove Mahindra Thar').click();
    await button('Remove for good Mahindra Thar').click();
    await page.getByRole('alert').filter({ hasText: 'cannot be removed' }).waitFor();
  });
  await check('logging out protects the admin page again', async () => {
    await button('Log out').click();
    await button('Log in').waitFor();
    await page.reload();
    await button('Log in').waitFor();
  });

  await check('nothing is wider than a phone screen', async () => {
    await page.setViewportSize({ width: 320, height: 640 });
    for (const path of ['/', '/cars', '/book?car=C001', '/return', '/admin']) {
      await page.goto(SITE + path);
      await page.waitForLoadState('networkidle');
      expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
    }
  });
  await check('every page says what is wrong when the backend is down', async () => {
    await stop(backend);
    for (const path of ['/', '/cars', '/book', '/admin']) {
      await page.goto(SITE + path);
      await see('The booking system is not answering');
      await button('Try again').first().waitFor();
      await accessible();
    }
  });
} finally {
  await browser?.close();
  await Promise.all(programs.map(stop));
  rmSync(folder, { recursive: true, force: true, maxRetries: 5, retryDelay: 200 });
}
console.log(failures ? `\n${failures} failed` : '\nAll passed');
process.exitCode = failures ? 1 : 0;
