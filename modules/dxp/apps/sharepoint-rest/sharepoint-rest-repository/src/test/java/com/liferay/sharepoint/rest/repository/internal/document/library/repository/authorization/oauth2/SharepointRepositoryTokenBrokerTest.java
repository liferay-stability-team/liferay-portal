/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2;

import com.liferay.document.library.repository.authorization.oauth2.Token;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.sharepoint.rest.repository.internal.configuration.SharepointRepositoryConfiguration;

import com.microsoft.aad.msal4j.ConfidentialClientApplication;
import com.microsoft.aad.msal4j.IAccount;
import com.microsoft.aad.msal4j.IAuthenticationResult;
import com.microsoft.aad.msal4j.IClientCredential;
import com.microsoft.aad.msal4j.MsalInteractionRequiredException;
import com.microsoft.aad.msal4j.MsalServiceException;
import com.microsoft.aad.msal4j.SilentParameters;
import com.microsoft.aad.msal4j.TokenCache;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Chaitanya Sammetla
 */
public class SharepointRepositoryTokenBrokerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		ConfidentialClientApplication.Builder builder = Mockito.mock(
			ConfidentialClientApplication.Builder.class);

		Mockito.when(
			builder.authority(Mockito.anyString())
		).thenReturn(
			builder
		);

		Mockito.when(
			builder.build()
		).thenReturn(
			_confidentialClientApplication
		);

		_confidentialClientApplicationMockedStatic = Mockito.mockStatic(
			ConfidentialClientApplication.class);

		_confidentialClientApplicationMockedStatic.when(
			() -> ConfidentialClientApplication.builder(
				Mockito.anyString(), Mockito.any(IClientCredential.class))
		).thenReturn(
			builder
		);

		Mockito.when(
			_confidentialClientApplication.tokenCache()
		).thenReturn(
			Mockito.mock(TokenCache.class)
		);

		Mockito.when(
			_sharepointRepositoryConfiguration.clientId()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_sharepointRepositoryConfiguration.clientSecret()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_sharepointRepositoryConfiguration.scope()
		).thenReturn(
			"https://" + RandomTestUtil.randomString() + "/.default"
		);

		Mockito.when(
			_sharepointRepositoryConfiguration.tenantId()
		).thenReturn(
			RandomTestUtil.randomString()
		);
	}

	@After
	public void tearDown() {
		_confidentialClientApplicationMockedStatic.close();
	}

	@Test
	public void testRequestAccessTokenSilently() throws Exception {
		_mockGetAccounts(Collections.singleton(Mockito.mock(IAccount.class)));

		IAuthenticationResult iAuthenticationResult = Mockito.mock(
			IAuthenticationResult.class);

		String accessToken = RandomTestUtil.randomString();

		Mockito.when(
			iAuthenticationResult.accessToken()
		).thenReturn(
			accessToken
		);

		Mockito.when(
			_confidentialClientApplication.acquireTokenSilently(
				Mockito.any(SilentParameters.class))
		).thenReturn(
			CompletableFuture.completedFuture(iAuthenticationResult)
		);

		SharepointRepositoryAuthenticationResult
			sharepointRepositoryAuthenticationResult =
				_sharepointRepositoryTokenBroker.requestAccessTokenSilently(
					_token);

		Assert.assertEquals(
			accessToken,
			sharepointRepositoryAuthenticationResult.getAccessToken());
	}

	@Test
	public void testRequestAccessTokenSilentlyWhenInteractionIsRequired()
		throws Exception {

		_mockGetAccounts(Collections.singleton(Mockito.mock(IAccount.class)));

		MsalInteractionRequiredException msalInteractionRequiredException =
			Mockito.mock(MsalInteractionRequiredException.class);

		_mockAcquireTokenSilentlyFailure(msalInteractionRequiredException);

		try {
			_sharepointRepositoryTokenBroker.requestAccessTokenSilently(_token);

			Assert.fail();
		}
		catch (SharepointRepositoryInteractionRequiredException
					sharepointRepositoryInteractionRequiredException) {

			Assert.assertSame(
				msalInteractionRequiredException,
				sharepointRepositoryInteractionRequiredException.getCause());
		}
	}

	@Test
	public void testRequestAccessTokenSilentlyWhenInvalidGrant()
		throws Exception {

		_mockGetAccounts(Collections.singleton(Mockito.mock(IAccount.class)));

		_mockAcquireTokenSilentlyFailure(
			new MsalServiceException(
				"AADSTS50173: The provided grant has expired due to it being " +
					"revoked",
				"invalid_grant"));

		try {
			_sharepointRepositoryTokenBroker.requestAccessTokenSilently(_token);

			Assert.fail();
		}
		catch (SharepointRepositoryInteractionRequiredException
					sharepointRepositoryInteractionRequiredException) {

			Assert.assertTrue(
				sharepointRepositoryInteractionRequiredException.
					getCause() instanceof MsalServiceException);
		}
	}

	@Test
	public void testRequestAccessTokenSilentlyWhenServiceIsUnavailable()
		throws Exception {

		_mockGetAccounts(Collections.singleton(Mockito.mock(IAccount.class)));

		MsalServiceException msalServiceException = new MsalServiceException(
			RandomTestUtil.randomString(), "temporarily_unavailable");

		_mockAcquireTokenSilentlyFailure(msalServiceException);

		try {
			_sharepointRepositoryTokenBroker.requestAccessTokenSilently(_token);

			Assert.fail();
		}
		catch (ExecutionException executionException) {
			Assert.assertSame(
				msalServiceException, executionException.getCause());
		}
	}

	@Test
	public void testRequestAccessTokenSilentlyWithoutAccount()
		throws Exception {

		_mockGetAccounts(Collections.emptySet());

		try {
			_sharepointRepositoryTokenBroker.requestAccessTokenSilently(_token);

			Assert.fail();
		}
		catch (SharepointRepositoryInteractionRequiredException
					sharepointRepositoryInteractionRequiredException) {

			Assert.assertEquals(
				"The token cache does not contain an account",
				sharepointRepositoryInteractionRequiredException.getMessage());
		}

		Mockito.verify(
			_confidentialClientApplication, Mockito.never()
		).acquireTokenSilently(
			Mockito.any(SilentParameters.class)
		);
	}

	private void _mockAcquireTokenSilentlyFailure(Throwable throwable)
		throws Exception {

		Mockito.when(
			_confidentialClientApplication.acquireTokenSilently(
				Mockito.any(SilentParameters.class))
		).thenReturn(
			CompletableFuture.failedFuture(throwable)
		);
	}

	private void _mockGetAccounts(Set<IAccount> iAccounts) {
		Mockito.when(
			_confidentialClientApplication.getAccounts()
		).thenReturn(
			CompletableFuture.completedFuture(iAccounts)
		);
	}

	private final ConfidentialClientApplication _confidentialClientApplication =
		Mockito.mock(ConfidentialClientApplication.class);
	private MockedStatic<ConfidentialClientApplication>
		_confidentialClientApplicationMockedStatic;
	private final SharepointRepositoryConfiguration
		_sharepointRepositoryConfiguration = Mockito.mock(
			SharepointRepositoryConfiguration.class);
	private final SharepointRepositoryTokenBroker
		_sharepointRepositoryTokenBroker = new SharepointRepositoryTokenBroker(
			Collections.emptyMap(), _sharepointRepositoryConfiguration);
	private final Token _token = SharepointRepositoryToken.newInstance(
		RandomTestUtil.randomString());

}