/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.capability;

import com.liferay.document.library.repository.authorization.oauth2.Token;
import com.liferay.document.library.repository.authorization.oauth2.TokenStore;
import com.liferay.portal.kernel.repository.DocumentRepository;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.sharepoint.rest.repository.internal.configuration.SharepointRepositoryConfiguration;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryAuthenticationResult;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryInteractionRequiredException;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryToken;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryTokenBroker;

import jakarta.portlet.PortletRequest;
import jakarta.portlet.PortletResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Chaitanya Sammetla
 */
public class SharepointRepositoryAuthorizationCapabilityTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Portal portal = Mockito.mock(Portal.class);

		Mockito.when(
			portal.getAbsoluteURL(
				Mockito.any(HttpServletRequest.class), Mockito.anyString())
		).thenReturn(
			"http://localhost:8080/c/document_library/sharepoint/oauth2"
		);

		Mockito.when(
			portal.getHttpServletRequest(Mockito.any(PortletRequest.class))
		).thenReturn(
			_mockHttpServletRequest
		);

		Mockito.when(
			portal.getOriginalServletRequest(
				Mockito.any(HttpServletRequest.class))
		).thenAnswer(
			invocationOnMock -> invocationOnMock.getArgument(0)
		);

		Mockito.when(
			portal.getUserId(Mockito.any(HttpServletRequest.class))
		).thenReturn(
			_USER_ID
		);

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(portal);

		Mockito.when(
			_sharepointRepositoryConfiguration.name()
		).thenReturn(
			_NAME
		);

		Mockito.when(
			_sharepointRepositoryTokenBroker.getAuthorizationRequestUrl(
				Mockito.anyString(), Mockito.anyString(), Mockito.anyString())
		).thenReturn(
			_AUTHORIZATION_REQUEST_URL
		);

		Mockito.when(
			_tokenStore.get(_NAME, _USER_ID)
		).thenReturn(
			_token
		);

		_sharepointRepositoryAuthorizationCapability =
			new SharepointRepositoryAuthorizationCapability(
				Mockito.mock(DocumentRepository.class), _tokenStore,
				_sharepointRepositoryConfiguration,
				_sharepointRepositoryTokenBroker);
	}

	@Test
	public void testAuthorizeWhenInteractionIsRequired() throws Exception {
		_mockInteractionRequired();

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_sharepointRepositoryAuthorizationCapability.authorize(
			_mockHttpServletRequest, mockHttpServletResponse);

		Mockito.verify(
			_tokenStore
		).delete(
			_NAME, _USER_ID
		);

		Assert.assertEquals(
			_AUTHORIZATION_REQUEST_URL,
			mockHttpServletResponse.getRedirectedUrl());
	}

	@Test
	public void testAuthorizeWhenTokenIsValid() throws Exception {
		Token refreshedToken = _mockValidToken();

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_sharepointRepositoryAuthorizationCapability.authorize(
			_mockHttpServletRequest, mockHttpServletResponse);

		Mockito.verify(
			_tokenStore
		).save(
			_NAME, _USER_ID, refreshedToken
		);

		Mockito.verify(
			_tokenStore, Mockito.never()
		).delete(
			Mockito.anyString(), Mockito.anyLong()
		);

		Assert.assertNull(mockHttpServletResponse.getRedirectedUrl());
	}

	@Test
	public void testHasCustomRedirectFlowWhenInteractionIsRequired()
		throws Exception {

		_mockInteractionRequired();

		Assert.assertTrue(
			_sharepointRepositoryAuthorizationCapability.hasCustomRedirectFlow(
				Mockito.mock(PortletRequest.class),
				Mockito.mock(PortletResponse.class)));

		Mockito.verify(
			_tokenStore
		).delete(
			_NAME, _USER_ID
		);
	}

	@Test
	public void testHasCustomRedirectFlowWhenTokenIsValid() throws Exception {
		Token refreshedToken = _mockValidToken();

		Assert.assertFalse(
			_sharepointRepositoryAuthorizationCapability.hasCustomRedirectFlow(
				Mockito.mock(PortletRequest.class),
				Mockito.mock(PortletResponse.class)));

		Mockito.verify(
			_tokenStore
		).save(
			_NAME, _USER_ID, refreshedToken
		);

		Mockito.verify(
			_tokenStore, Mockito.never()
		).delete(
			Mockito.anyString(), Mockito.anyLong()
		);
	}

	private void _mockInteractionRequired() throws Exception {
		Mockito.when(
			_sharepointRepositoryTokenBroker.requestAccessTokenSilently(_token)
		).thenThrow(
			new SharepointRepositoryInteractionRequiredException(
				"AADSTS50173: The provided grant has expired due to it being " +
					"revoked")
		);
	}

	private Token _mockValidToken() throws Exception {
		SharepointRepositoryAuthenticationResult
			sharepointRepositoryAuthenticationResult = Mockito.mock(
				SharepointRepositoryAuthenticationResult.class);

		Token refreshedToken = SharepointRepositoryToken.newInstance(
			RandomTestUtil.randomString());

		Mockito.when(
			sharepointRepositoryAuthenticationResult.getToken()
		).thenReturn(
			refreshedToken
		);

		Mockito.when(
			_sharepointRepositoryTokenBroker.requestAccessTokenSilently(_token)
		).thenReturn(
			sharepointRepositoryAuthenticationResult
		);

		return refreshedToken;
	}

	private static final String _AUTHORIZATION_REQUEST_URL =
		"https://login.microsoftonline.com/" + RandomTestUtil.randomString();

	private static final String _NAME = RandomTestUtil.randomString();

	private static final long _USER_ID = RandomTestUtil.randomLong();

	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest();
	private SharepointRepositoryAuthorizationCapability
		_sharepointRepositoryAuthorizationCapability;
	private final SharepointRepositoryConfiguration
		_sharepointRepositoryConfiguration = Mockito.mock(
			SharepointRepositoryConfiguration.class);
	private final SharepointRepositoryTokenBroker
		_sharepointRepositoryTokenBroker = Mockito.mock(
			SharepointRepositoryTokenBroker.class);
	private final Token _token = SharepointRepositoryToken.newInstance(
		RandomTestUtil.randomString());
	private final TokenStore _tokenStore = Mockito.mock(TokenStore.class);

}