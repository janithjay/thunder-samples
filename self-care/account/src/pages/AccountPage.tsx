// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

import {ActiveSessions, ChangeCredential, UserIcon, UserProfile, Passkeys, OrganizationUnitSwitcher} from '@thunderid/react';
import {useState, type ComponentType, type ReactElement} from 'react';
import {useSearchParams} from 'react-router';
import AccountHome from '../components/AccountHome';

function HomeIcon(): ReactElement {
  return (
    <svg
      width="20"
      height="20"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.75"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M3 12l9-9 9 9" />
      <path d="M5 10v10h14V10" />
    </svg>
  );
}

// SDK icon, sized to match the other 20px icons.
function PersonIcon(): ReactElement {
  return <UserIcon width={20} height={20} strokeWidth={1.75} aria-hidden="true" />;
}

function ShieldIcon(): ReactElement {
  return (
    <svg
      width="20"
      height="20"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.75"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />
    </svg>
  );
}

function DevicesIcon(): ReactElement {
  return (
    <svg
      width="20"
      height="20"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.75"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <rect x="2" y="4" width="14" height="10" rx="1.5" />
      <path d="M1 17h16" />
      <rect x="17" y="8" width="6" height="12" rx="1.5" />
    </svg>
  );
}

function ChevronIcon(): ReactElement {
  return (
    <svg
      width="14"
      height="14"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M6 9l6 6 6-6" />
    </svg>
  );
}

type Tab = 'home' | 'personal' | 'security' | 'devices';

interface TabItem {
  id: Tab;
  label: string;
  icon: ComponentType;
}

const TABS: TabItem[] = [
  {id: 'home', label: 'Home', icon: HomeIcon},
  {id: 'personal', label: 'Personal info', icon: PersonIcon},
  {id: 'security', label: 'Security', icon: ShieldIcon},
  {id: 'devices', label: 'Devices', icon: DevicesIcon},
];

interface Credential {
  attribute: string;
  title: string;
  description: string;
  cta: string;
}

// Add new credential types here; each one gets its own card on the Security tab.
const CREDENTIALS: Credential[] = [
  {attribute: 'password', title: 'Password', description: 'Used to sign in to your account.', cta: 'Change password'},
];

function CredentialCard({attribute, title, description, cta}: Credential): ReactElement {
  const [open, setOpen] = useState<boolean>(false);
  const close = (): void => setOpen(false);

  return (
    <div className="account-security-card">
      <div className="account-security-card-row">
        <div>
          <div className="account-security-card-title">{title}</div>
          <div className="account-security-card-desc">{description}</div>
        </div>
        <button
          type="button"
          className="account-security-card-cta"
          aria-expanded={open}
          onClick={() => (open ? close() : setOpen(true))}
        >
          {cta}
          <span className={`account-security-card-chevron${open ? ' account-security-card-chevron--open' : ''}`}>
            <ChevronIcon />
          </span>
        </button>
      </div>
      {open && (
        <div className="account-security-card-form">
          <ChangeCredential attribute={attribute} title="" onSuccess={close} />
        </div>
      )}
    </div>
  );
}

const isTab = (value: string | null): value is Tab => TABS.some((t) => t.id === value);

// Google Account-style layout: a persistent left nav switching between tabs of
// content on the right, rather than a single scrolling page or a modal.
export default function AccountPage(): ReactElement {
  const [searchParams, setSearchParams] = useSearchParams();
  // The URL is the source of truth, so browser back/forward also switch tabs.
  const requestedTab: string | null = searchParams.get('tab');
  const tab: Tab = isTab(requestedTab) ? requestedTab : 'home';

  const selectTab = (id: Tab): void => {
    setSearchParams(id === 'home' ? {} : {tab: id});
  };

  return (
    <div className="account-page">
      <aside className="account-sidebar">
        <h1 className="account-sidebar-title">Account</h1>
        <nav className="account-nav">
          {TABS.map(({id, label, icon: Icon}) => (
            <button
              key={id}
              type="button"
              className={`account-nav-item${tab === id ? ' account-nav-item--active' : ''}`}
              aria-current={tab === id ? 'page' : undefined}
              onClick={() => selectTab(id)}
            >
              <Icon />
              {label}
            </button>
          ))}
        </nav>
      </aside>

      <main className="account-content">
        <div className="account-content-inner">
          {tab === 'home' && <AccountHome onNavigate={selectTab} />}

          {tab === 'personal' && (
            <>
              <h2 className="account-content-title">Personal info</h2>
              <p className="account-content-subtitle">Manage the basic profile info others may see.</p>
              <UserProfile />
            </>
          )}

          {tab === 'security' && (
            <>
              <h2 className="account-content-title">Security</h2>
              <p className="account-content-subtitle">Manage your password and other credentials.</p>
              <div className="account-security-list">
              <ChangeCredential />
              <Passkeys />
              </div>
            </>
          )}

          {tab === 'devices' && (
            <>
              <h2 className="account-content-title">Your devices</h2>
              <p className="account-content-subtitle">
                Where you&apos;re signed in, and the apps you used there. Sign out of any device you don&apos;t
                recognize.
              </p>
              <ActiveSessions />
            </>
          )}
        </div>
      </main>
    </div>
  );
}
