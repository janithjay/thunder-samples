// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

import {getMeSessions, getVerifiedAttributes, resolveLogoUri, UserAvatar, useThunderID} from '@thunderid/react';
import {useEffect, useState, type ReactElement, type ReactNode} from 'react';

// The SDK exports these functions but not their result types, so derive the types from them.
type SSOSessionListResponse = Awaited<ReturnType<typeof getMeSessions>>;
type SSOSession = SSOSessionListResponse['sessions'][number];
type User = Record<string, unknown> | null;

export type HomeTarget = 'personal' | 'security' | 'devices';

interface AccountHomeProps {
  onNavigate: (target: HomeTarget) => void;
}

// ─── Profile helpers ──────────────────────────────────────────────

// Profiles differ in how they name attributes, so read the first one that holds a value.
const pick = (user: User, keys: string[]): string | undefined =>
  keys
    .map((key: string): unknown => user?.[key])
    .find((value: unknown): value is string => typeof value === 'string' && value.trim().length > 0);

const GIVEN_NAME_KEYS: string[] = ['givenName', 'given_name', 'firstName', 'first_name'];
const FAMILY_NAME_KEYS: string[] = ['familyName', 'family_name', 'lastName', 'last_name'];
const EMAIL_KEYS: string[] = ['email', 'emailAddress', 'email_address'];
const PHONE_KEYS: string[] = ['mobileNumber', 'mobile', 'phoneNumber', 'phone_number', 'phone'];
const USERNAME_KEYS: string[] = ['username', 'preferred_username', 'userName'];

interface Profile {
  email?: string;
  emailVerified: boolean;
  fullName?: string;
  givenName?: string;
  phone?: string;
  phoneVerified: boolean;
  username?: string;
}

const readProfile = (user: User): Profile => {
  const givenName: string | undefined = pick(user, GIVEN_NAME_KEYS);
  const familyName: string | undefined = pick(user, FAMILY_NAME_KEYS);
  const verified: Record<string, unknown> =
    getVerifiedAttributes(user as Parameters<typeof getVerifiedAttributes>[0]) ?? {};
  const isVerified = (keys: string[]): boolean => keys.some((key: string): boolean => Boolean(verified[key]));

  return {
    email: pick(user, EMAIL_KEYS),
    emailVerified: isVerified(EMAIL_KEYS),
    fullName: [givenName, familyName].filter(Boolean).join(' ') || pick(user, ['name', 'displayName']),
    givenName,
    phone: pick(user, PHONE_KEYS),
    phoneVerified: isVerified(PHONE_KEYS),
    username: pick(user, USERNAME_KEYS),
  };
};

// ─── Session helpers ──────────────────────────────────────────────

const BROWSERS: [RegExp, string][] = [
  [/\bEdg(?:e|A|iOS)?\//, 'Edge'],
  [/\b(?:OPR|Opera)\//, 'Opera'],
  [/\bSamsungBrowser\//, 'Samsung Internet'],
  [/\b(?:Firefox|FxiOS)\//, 'Firefox'],
  [/\b(?:Chrome|CriOS)\//, 'Chrome'],
  [/\bVersion\/[\d.]+.*\bSafari\//, 'Safari'],
];

const OPERATING_SYSTEMS: [RegExp, string][] = [
  [/\bWindows\b/, 'Windows'],
  [/\b(?:iPhone|iPad|iPod)\b/, 'iOS'],
  [/\bAndroid\b/, 'Android'],
  [/\bCrOS\b/, 'ChromeOS'],
  [/\bMac OS X\b|\bMacintosh\b/, 'macOS'],
  [/\bLinux\b/, 'Linux'],
];

const MOBILE_OS: string[] = ['iOS', 'Android'];

interface Device {
  browser?: string;
  os?: string;
}

const describeDevice = (userAgent?: string): Device => {
  const match = (patterns: [RegExp, string][]): string | undefined =>
    userAgent ? patterns.find(([pattern]: [RegExp, string]) => pattern.test(userAgent))?.[1] : undefined;

  return {browser: match(BROWSERS), os: match(OPERATING_SYSTEMS)};
};

const deviceLabel = ({browser, os}: Device): string => {
  if (browser && os) return `${browser} on ${os}`;

  return browser ?? os ?? 'Unknown device';
};

const RELATIVE_UNITS: [Intl.RelativeTimeFormatUnit, number][] = [
  ['year', 31_536_000],
  ['month', 2_592_000],
  ['week', 604_800],
  ['day', 86_400],
  ['hour', 3_600],
  ['minute', 60],
];

const relativeTime = (iso?: string): string => {
  const time: number = iso ? Date.parse(iso) : Number.NaN;

  if (Number.isNaN(time)) return 'Unknown';

  const seconds: number = Math.round((time - Date.now()) / 1000);
  const format: Intl.RelativeTimeFormat = new Intl.RelativeTimeFormat(undefined, {numeric: 'auto'});
  const unit: [Intl.RelativeTimeFormatUnit, number] | undefined = RELATIVE_UNITS.find(
    ([, size]: [Intl.RelativeTimeFormatUnit, number]) => Math.abs(seconds) >= size,
  );

  return unit ? format.format(Math.round(seconds / unit[1]), unit[0]) : 'Just now';
};

const absoluteTime = (iso?: string): string | undefined => {
  const time: number = iso ? Date.parse(iso) : Number.NaN;

  return Number.isNaN(time)
    ? undefined
    : new Date(time).toLocaleString(undefined, {dateStyle: 'medium', timeStyle: 'short'});
};

interface ConnectedApp {
  id: string;
  lastActiveAt: string;
  logoUrl?: string;
  name: string;
}

// Every app the user signed in to, across all sessions, most recently used first.
const collectApps = (sessions: SSOSession[]): ConnectedApp[] => {
  const apps = new Map<string, ConnectedApp>();

  sessions.forEach((session: SSOSession) => {
    session.participants.forEach(({appId, appName, appLogoUrl, lastActiveAt}) => {
      const existing: ConnectedApp | undefined = apps.get(appId);

      if (!existing || Date.parse(lastActiveAt) > Date.parse(existing.lastActiveAt)) {
        apps.set(appId, {id: appId, lastActiveAt, logoUrl: appLogoUrl, name: appName ?? appId});
      }
    });
  });

  return [...apps.values()].sort(
    (a: ConnectedApp, b: ConnectedApp) => Date.parse(b.lastActiveAt) - Date.parse(a.lastActiveAt),
  );
};

const initials = (name: string): string =>
  name
    .split(/\s+/)
    .slice(0, 2)
    .map((part: string) => part.charAt(0).toUpperCase())
    .join('');

// ─── Data ─────────────────────────────────────────────────────────

interface Loadable<T> {
  data?: T;
  failed: boolean;
}

function useAccountActivity(): {passkeys: Loadable<number>; sessions: Loadable<SSOSession[]>} {
  const {baseUrl, http, instanceId} = useThunderID();
  const [sessions, setSessions] = useState<Loadable<SSOSession[]>>({failed: false});
  const [passkeys, setPasskeys] = useState<Loadable<number>>({failed: false});

  useEffect(() => {
    let active = true;

    getMeSessions({baseUrl, instanceId})
      .then((page: SSOSessionListResponse) => active && setSessions({data: page.sessions ?? [], failed: false}))
      .catch(() => active && setSessions({failed: true}));

    http
      .request({method: 'GET', url: `${baseUrl}/users/me/passkeys`})
      .then(
        (response: {data?: {passkeys?: unknown[]}}) =>
          active && setPasskeys({data: response.data?.passkeys?.length ?? 0, failed: false}),
      )
      .catch(() => active && setPasskeys({failed: true}));

    return (): void => {
      active = false;
    };
    // `http` is a new object on every render, so it is left out to fetch once.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [baseUrl, instanceId]);

  return {passkeys, sessions};
}

// ─── Icons ────────────────────────────────────────────────────────

function Svg({children, size = 20}: {children: ReactNode; size?: number}): ReactElement {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.75"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {children}
    </svg>
  );
}

const CheckIcon = (): ReactElement => (
  <Svg size={14}>
    <path d="M5 12l5 5L20 7" />
  </Svg>
);

const AlertIcon = (): ReactElement => (
  <Svg size={14}>
    <path d="M12 8v5" />
    <path d="M12 16.5v.01" />
  </Svg>
);

const ArrowIcon = (): ReactElement => (
  <Svg size={16}>
    <path d="M5 12h14" />
    <path d="M13 6l6 6-6 6" />
  </Svg>
);

const LaptopIcon = (): ReactElement => (
  <Svg>
    <rect x="4" y="5" width="16" height="11" rx="1.5" />
    <path d="M2 19h20" />
  </Svg>
);

const PhoneIcon = (): ReactElement => (
  <Svg>
    <rect x="7" y="2.5" width="10" height="19" rx="2" />
    <path d="M11 18.5h2" />
  </Svg>
);

const BuildingIcon = (): ReactElement => (
  <Svg size={14}>
    <rect x="5" y="3" width="14" height="18" rx="1" />
    <path d="M9 7h1M14 7h1M9 11h1M14 11h1M9 15h1M14 15h1" />
  </Svg>
);

// Card illustrations: a tinted disc with a simple glyph, in the spirit of the Google Account cards.
// They draw only in `--color-primary`, so they follow the brand color.
function Illustration({children}: {children: ReactNode}): ReactElement {
  return (
    <span className="home-illustration" aria-hidden="true">
      <svg width="64" height="64" viewBox="0 0 64 64" fill="none">
        <circle cx="32" cy="32" r="30" className="home-illustration-disc" />
        {children}
      </svg>
    </span>
  );
}

const ProfileArt = (): ReactElement => (
  <Illustration>
    <rect x="15" y="18" width="34" height="28" rx="4" className="home-illustration-paper" />
    <circle cx="25" cy="29" r="4.5" className="home-illustration-ink" />
    <path d="M18.5 40c1.2-3.6 3.6-5.5 6.5-5.5s5.3 1.9 6.5 5.5" className="home-illustration-ink" />
    <path d="M35 27h9M35 32h9M35 37h6" className="home-illustration-line" />
  </Illustration>
);

const ShieldArt = ({ok}: {ok: boolean}): ReactElement => (
  <Illustration>
    <path d="M32 50s14-6 14-17V20l-14-5-14 5v13c0 11 14 17 14 17z" className="home-illustration-paper" />
    {ok ? (
      <path d="M25 32.5l5 5 9-10" className="home-illustration-line" />
    ) : (
      <path d="M32 24v10M32 40v.01" className="home-illustration-line" />
    )}
  </Illustration>
);

const DevicesArt = (): ReactElement => (
  <Illustration>
    <rect x="18.5" y="22" width="22.5" height="15" rx="2" className="home-illustration-paper" />
    <path d="M16 40h27" className="home-illustration-line" />
    <rect x="39" y="27" width="9" height="15" rx="2" className="home-illustration-paper" />
    <path d="M43 38.5h1.5" className="home-illustration-line" />
  </Illustration>
);

const AppsArt = (): ReactElement => (
  <Illustration>
    <rect x="17" y="17" width="12" height="12" rx="3" className="home-illustration-paper" />
    <rect x="35" y="17" width="12" height="12" rx="3" className="home-illustration-paper" />
    <rect x="17" y="35" width="12" height="12" rx="3" className="home-illustration-paper" />
    <circle cx="41" cy="41" r="6" className="home-illustration-ink" />
  </Illustration>
);

// ─── Building blocks ──────────────────────────────────────────────

// An app's logo, or its initials when it has none or the image fails to load. A logo is not always
// an image URL: ThunderID also stores `avatar:` URIs, which resolve to a generated image, and
// `emoji:` URIs, which resolve to a glyph. `resolveLogoUri` handles all three, as the SDK's own
// components do.
function AppLogo({name, url = undefined}: {name: string; url?: string}): ReactElement {
  // Remembers the image that failed, so a new logo gets its own attempt.
  const [failedSrc, setFailedSrc] = useState<string | undefined>(undefined);
  const logo: ReturnType<typeof resolveLogoUri> | undefined = url ? resolveLogoUri(url, name) : undefined;

  let content: ReactNode = initials(name);

  if (logo?.kind === 'emoji' && logo.glyph) {
    content = <span className="home-app-logo-glyph">{logo.glyph}</span>;
  } else if (logo?.imgSrc && logo.imgSrc !== failedSrc) {
    const src: string = logo.imgSrc;

    content = <img src={src} alt="" onError={() => setFailedSrc(src)} />;
  }

  return <span className="home-app-logo">{content}</span>;
}

interface CardProps {
  art: ReactNode;
  children: ReactNode;
  className?: string;
  footer: string;
  onFooter: () => void;
  summary: ReactNode;
  title: string;
}

function HomeCard({art, children, className = '', footer, onFooter, summary, title}: CardProps): ReactElement {
  return (
    <section className={`home-card ${className}`.trim()}>
      <div className="home-card-body">
        <div className="home-card-head">
          <div>
            <h3 className="home-card-title">{title}</h3>
            <p className="home-card-summary">{summary}</p>
          </div>
          {art}
        </div>
        {children}
      </div>
      <button type="button" className="home-card-footer" onClick={onFooter}>
        {footer}
        <ArrowIcon />
      </button>
    </section>
  );
}

function Pill({ok, children}: {ok: boolean; children: ReactNode}): ReactElement {
  return <span className={`home-pill home-pill--${ok ? 'ok' : 'warn'}`}>{children}</span>;
}

function Skeleton({rows = 2}: {rows?: number}): ReactElement {
  return (
    <div className="home-skeleton" aria-label="Loading">
      {Array.from({length: rows}, (_: unknown, index: number) => (
        <span key={index} className="home-skeleton-row" />
      ))}
    </div>
  );
}

// ─── Page ─────────────────────────────────────────────────────────

interface CheckupItem {
  // What fixes the tip: a button in the row, labelled with the verb.
  action?: {label: string; onClick: () => void};
  detail: string;
  label: string;
  ok: boolean;
}

// The Home tab: a Google Account-style overview of the signed-in user's profile, security, devices,
// and apps, each linking to the tab where it is managed.
export default function AccountHome({onNavigate}: AccountHomeProps): ReactElement {
  const context = useThunderID();
  const user: User = context.user as User;
  const {currentOrganizationUnit} = context;
  const {passkeys, sessions} = useAccountActivity();
  const profile: Profile = readProfile(user);

  const sessionList: SSOSession[] = sessions.data ?? [];
  const current: SSOSession | undefined = sessionList.find((session: SSOSession) => session.isCurrent);
  const otherSessions: number = sessionList.filter((session: SSOSession) => !session.isCurrent).length;
  const apps: ConnectedApp[] = collectApps(sessionList);

  const checkup: CheckupItem[] = [
    ...(passkeys.data !== undefined
      ? [
          {
            label: 'Passkeys',
            ok: passkeys.data > 0,
            detail:
              passkeys.data > 0
                ? `${passkeys.data} passkey${passkeys.data === 1 ? '' : 's'} added`
                : 'Add a passkey for faster, phishing-resistant sign-in',
          },
        ]
      : []),
    ...(profile.email
      ? [
          {
            label: 'Recovery email',
            ok: profile.emailVerified,
            detail: profile.emailVerified ? profile.email : `${profile.email} is not verified`,
            action: profile.emailVerified
              ? undefined
              : // Email verification lives on the Personal info tab, next to the email itself.
                {label: 'Verify', onClick: () => onNavigate('personal')},
          },
        ]
      : [
          {
            label: 'Recovery email',
            ok: false,
            detail: 'Add an email to recover your account',
            action: {label: 'Add', onClick: () => onNavigate('personal')},
          },
        ]),
    ...(sessions.data
      ? [
          {
            label: 'Other signed-in devices',
            ok: otherSessions === 0,
            detail:
              otherSessions === 0
                ? 'Only this device is signed in'
                : `Signed in on ${otherSessions} other device${otherSessions === 1 ? '' : 's'}`,
            action: otherSessions === 0 ? undefined : {label: 'Review', onClick: () => onNavigate('devices')},
          },
        ]
      : []),
  ];

  const tips: number = checkup.filter((item: CheckupItem) => !item.ok).length;
  const greeting: string = profile.fullName ?? profile.username ?? 'there';

  return (
    <div className="home">
      <header className="home-hero">
        <div className="home-hero-avatar">
          <UserAvatar size={88} />
        </div>
        <h2 className="home-hero-title">Welcome, {greeting}</h2>
        <p className="home-hero-subtitle">Manage your info and security to make ThunderID work better for you.</p>
        <div className="home-hero-meta">
          {profile.email && <span className="home-chip">{profile.email}</span>}
          {currentOrganizationUnit?.name && (
            <span className="home-chip">
              <BuildingIcon />
              {currentOrganizationUnit.name}
            </span>
          )}
        </div>
      </header>

      <div className="home-grid">
        <HomeCard
          title="Personal info"
          summary="Your basic info, like your name and how people reach you."
          art={<ProfileArt />}
          footer="Manage your personal info"
          onFooter={() => onNavigate('personal')}
        >
          <dl className="home-fields">
            <div className="home-field">
              <dt>Name</dt>
              <dd>{profile.fullName ?? <span className="home-muted">Not set</span>}</dd>
            </div>
            {profile.username && (
              <div className="home-field">
                <dt>Username</dt>
                <dd>{profile.username}</dd>
              </div>
            )}
            <div className="home-field">
              <dt>Email</dt>
              <dd>
                {profile.email ? (
                  <>
                    <span className="home-truncate">{profile.email}</span>
                    <Pill ok={profile.emailVerified}>{profile.emailVerified ? 'Verified' : 'Unverified'}</Pill>
                  </>
                ) : (
                  <span className="home-muted">Not set</span>
                )}
              </dd>
            </div>
            <div className="home-field">
              <dt>Phone</dt>
              <dd>
                {profile.phone ? (
                  <>
                    <span className="home-truncate">{profile.phone}</span>
                    {profile.phoneVerified && <Pill ok>Verified</Pill>}
                  </>
                ) : (
                  <span className="home-muted">Not set</span>
                )}
              </dd>
            </div>
          </dl>
        </HomeCard>

        <HomeCard
          title={tips === 0 ? 'Your account is protected' : `You have ${tips} security tip${tips === 1 ? '' : 's'}`}
          summary={
            tips === 0
              ? 'The Security Checkup found no recommended actions.'
              : 'Act on these recommendations to keep your account safe.'
          }
          art={<ShieldArt ok={tips === 0} />}
          footer="Review security"
          onFooter={() => onNavigate('security')}
        >
          <ul className="home-checkup">
            {checkup.map((item: CheckupItem) => (
              <li key={item.label} className="home-checkup-item">
                <span className={`home-checkup-icon home-checkup-icon--${item.ok ? 'ok' : 'warn'}`}>
                  {item.ok ? <CheckIcon /> : <AlertIcon />}
                </span>
                <span className="home-checkup-text">
                  <span className="home-checkup-label">{item.label}</span>
                  <span className="home-checkup-detail">{item.detail}</span>
                </span>
                {item.action && (
                  <button type="button" className="home-checkup-action" onClick={item.action.onClick}>
                    {item.action.label}
                  </button>
                )}
              </li>
            ))}
            {(sessions.data === undefined || passkeys.data === undefined) && !sessions.failed && !passkeys.failed && (
              <Skeleton rows={1} />
            )}
          </ul>
        </HomeCard>

        <HomeCard
          title="Your devices"
          summary={
            sessions.data
              ? `You're signed in on ${sessionList.length} device${sessionList.length === 1 ? '' : 's'}.`
              : 'Where you are signed in.'
          }
          art={<DevicesArt />}
          footer="Manage all devices"
          onFooter={() => onNavigate('devices')}
        >
          {sessions.failed && <p className="home-muted">Your devices could not be loaded.</p>}
          {!sessions.failed && !sessions.data && <Skeleton rows={3} />}
          {sessions.data && (
            <ul className="home-list">
              {[...sessionList]
                .sort((a: SSOSession, b: SSOSession) => Number(b.isCurrent) - Number(a.isCurrent))
                .slice(0, 3)
                .map((session: SSOSession) => {
                  const device: Device = describeDevice(session.userAgent);

                  return (
                    <li key={session.id} className="home-list-item">
                      <span className="home-list-icon">
                        {device.os && MOBILE_OS.includes(device.os) ? <PhoneIcon /> : <LaptopIcon />}
                      </span>
                      <span className="home-list-text">
                        <span className="home-list-title">{deviceLabel(device)}</span>
                        <span className="home-list-detail">
                          {session.isCurrent ? 'Active now' : `Last active ${relativeTime(session.lastActiveAt)}`}
                          {session.lastActiveIp ? ` · ${session.lastActiveIp}` : ''}
                        </span>
                      </span>
                      {session.isCurrent && <span className="home-badge">This device</span>}
                    </li>
                  );
                })}
            </ul>
          )}
        </HomeCard>

        <HomeCard
          title="Apps you use"
          summary="Apps you signed in to with your ThunderID account."
          art={<AppsArt />}
          footer="Review sign-ins"
          onFooter={() => onNavigate('devices')}
        >
          {sessions.failed && <p className="home-muted">Your apps could not be loaded.</p>}
          {!sessions.failed && !sessions.data && <Skeleton rows={3} />}
          {sessions.data && apps.length === 0 && <p className="home-muted">No apps yet.</p>}
          {sessions.data && apps.length > 0 && (
            <ul className="home-list">
              {apps.slice(0, 4).map((app: ConnectedApp) => (
                <li key={app.id} className="home-list-item">
                  <AppLogo name={app.name} url={app.logoUrl} />
                  <span className="home-list-text">
                    <span className="home-list-title">{app.name}</span>
                    <span className="home-list-detail">Last used {relativeTime(app.lastActiveAt)}</span>
                  </span>
                </li>
              ))}
            </ul>
          )}
        </HomeCard>
      </div>

      {current && (
        <p className="home-footnote">
          Signed in {absoluteTime(current.authenticatedAt) ? `on ${absoluteTime(current.authenticatedAt)}` : ''}
          {(() => {
            const device: Device = describeDevice(current.userAgent);

            return device.browser || device.os ? ` with ${deviceLabel(device)}` : '';
          })()}
          .
        </p>
      )}
    </div>
  );
}
