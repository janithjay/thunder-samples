// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

import {Loading, SignedIn, SignedOut, SignInButton, UserDropdown, useTheme, useThunderID} from '@thunderid/react';
import {useEffect, type ReactElement} from 'react';
import {Link, Outlet, useNavigate} from 'react-router';
import AppLogo from './AppLogo';
import ThemeToggle from './ThemeToggle';
import useBrandTheme from '../hooks/useBrandTheme';

export default function Nav(): ReactElement {
  const navigate = useNavigate();
  const {meta} = useThunderID();
  const {colorScheme, toggleTheme} = useTheme();
  const dark: boolean = colorScheme === 'dark';
  const appName: string = meta?.application?.name ?? 'My Account';

  useBrandTheme(appName);

  // On the root element only, so the brand colors set there (see useBrandTheme) are not shadowed by
  // the dark palette redeclared on a descendant.
  useEffect(() => {
    document.documentElement.setAttribute('data-theme', dark ? 'dark' : '');
  }, [dark]);

  return (
    <div className="app">
      <nav className="nav">
        <Link to="/" className="nav-logo">
          <AppLogo className="brand-logo brand-logo--nav" name={appName} url={meta?.application?.logoUrl} />
          <span className="wordmark-name">{appName}</span>
        </Link>
        <div className="nav-actions">
          <ThemeToggle dark={dark} onToggle={toggleTheme} />
          <SignedIn>
            <UserDropdown
              showTriggerLabel
              manageProfileLabel="Account"
              onManageProfile={() => void navigate('/account')}
            />
          </SignedIn>
          <SignedOut>
            <SignInButton />
          </SignedOut>
        </div>
      </nav>

      <Loading>
        <div className="loading-screen">Loading</div>
      </Loading>

      <Outlet />
    </div>
  );
}
