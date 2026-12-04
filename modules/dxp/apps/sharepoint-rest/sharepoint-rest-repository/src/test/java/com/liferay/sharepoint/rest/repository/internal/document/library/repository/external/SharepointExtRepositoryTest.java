/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.sharepoint.rest.repository.internal.document.library.repository.external;

import com.liferay.document.library.repository.authorization.oauth2.Token;
import com.liferay.document.library.repository.authorization.oauth2.TokenStore;
import com.liferay.document.library.repository.external.ExtRepositoryFileVersion;
import com.liferay.document.library.repository.external.ExtRepositoryFileVersionDescriptor;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.sharepoint.rest.repository.internal.configuration.SharepointRepositoryConfiguration;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryInteractionRequiredException;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryToken;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryTokenBroker;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.util.SharepointRepositoryTokenBrokerFactoryUtil;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.external.model.SharepointFileEntry;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.external.model.SharepointFileVersion;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Akhash Ramprakash
 */
public class SharepointExtRepositoryTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetAccessTokenWhenInteractionIsRequired() throws Exception {
		SharepointRepositoryConfiguration sharepointRepositoryConfiguration =
			Mockito.mock(SharepointRepositoryConfiguration.class);

		String name = RandomTestUtil.randomString();

		Mockito.when(
			sharepointRepositoryConfiguration.name()
		).thenReturn(
			name
		);

		long userId = RandomTestUtil.randomLong();

		Token token = SharepointRepositoryToken.newInstance(
			RandomTestUtil.randomString());

		TokenStore tokenStore = Mockito.mock(TokenStore.class);

		Mockito.when(
			tokenStore.get(name, userId)
		).thenReturn(
			token
		);

		SharepointRepositoryTokenBroker sharepointRepositoryTokenBroker =
			Mockito.mock(SharepointRepositoryTokenBroker.class);

		SharepointRepositoryInteractionRequiredException
			sharepointRepositoryInteractionRequiredException =
				new SharepointRepositoryInteractionRequiredException(
					"AADSTS50079: The user must enroll in multi-factor " +
						"authentication");

		Mockito.when(
			sharepointRepositoryTokenBroker.requestAccessTokenSilently(token)
		).thenThrow(
			sharepointRepositoryInteractionRequiredException
		);

		String originalName = PrincipalThreadLocal.getName();

		PrincipalThreadLocal.setName(userId);

		try (MockedStatic<SharepointRepositoryTokenBrokerFactoryUtil>
				sharepointRepositoryTokenBrokerFactoryUtilMockedStatic =
					Mockito.mockStatic(
						SharepointRepositoryTokenBrokerFactoryUtil.class)) {

			sharepointRepositoryTokenBrokerFactoryUtilMockedStatic.when(
				() -> SharepointRepositoryTokenBrokerFactoryUtil.create(
					Mockito.anyMap(),
					Mockito.eq(sharepointRepositoryConfiguration))
			).thenReturn(
				sharepointRepositoryTokenBroker
			);

			try {
				ReflectionTestUtil.invoke(
					new SharepointExtRepository(
						Collections.emptyMap(),
						sharepointRepositoryConfiguration, tokenStore),
					"_getAccessToken", new Class<?>[0]);

				Assert.fail();
			}
			catch (Exception exception) {
				Assert.assertSame(
					sharepointRepositoryInteractionRequiredException,
					exception);
			}
		}
		finally {
			PrincipalThreadLocal.setName(originalName);
		}

		Mockito.verify(
			tokenStore
		).delete(
			name, userId
		);
	}

	@Test
	public void testGetExtRepositoryFileVersion() throws Exception {
		SharepointExtRepository sharepointExtRepository = Mockito.spy(
			new SharepointExtRepository(
				Collections.emptyMap(),
				Mockito.mock(SharepointRepositoryConfiguration.class),
				Mockito.mock(TokenStore.class)));

		String extRepositoryModelKey = "/" + RandomTestUtil.randomString();
		String version = RandomTestUtil.randomString();

		SharepointFileEntry sharepointFileEntry = new SharepointFileEntry(
			extRepositoryModelKey, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.nextDate(),
			RandomTestUtil.nextDate(), RandomTestUtil.randomLong(),
			extRepositoryModelKey + ":" + RandomTestUtil.randomInt(), version,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomLong(), null);

		ExtRepositoryFileVersion latestExtRepositoryFileVersion =
			sharepointFileEntry.asFileVersion();

		ExtRepositoryFileVersionDescriptor extRepositoryFileVersionDescriptor =
			sharepointExtRepository.getExtRepositoryFileVersionDescriptor(
				latestExtRepositoryFileVersion.getExtRepositoryModelKey());

		Assert.assertSame(
			latestExtRepositoryFileVersion,
			sharepointExtRepository.getExtRepositoryFileVersion(
				sharepointFileEntry,
				extRepositoryFileVersionDescriptor.getVersion()));

		Assert.assertSame(
			latestExtRepositoryFileVersion,
			sharepointExtRepository.getExtRepositoryFileVersion(
				sharepointFileEntry, version));

		Mockito.verify(
			sharepointExtRepository, Mockito.never()
		).getExtRepositoryFileVersions(
			sharepointFileEntry
		);

		String olderVersion = RandomTestUtil.randomString();

		ExtRepositoryFileVersion olderExtRepositoryFileVersion =
			new SharepointFileVersion(
				extRepositoryModelKey + ":" + olderVersion, olderVersion,
				RandomTestUtil.randomString(), RandomTestUtil.nextDate(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomLong(), sharepointFileEntry);

		Mockito.doReturn(
			Arrays.asList(
				latestExtRepositoryFileVersion, olderExtRepositoryFileVersion)
		).when(
			sharepointExtRepository
		).getExtRepositoryFileVersions(
			sharepointFileEntry
		);

		Assert.assertSame(
			olderExtRepositoryFileVersion,
			sharepointExtRepository.getExtRepositoryFileVersion(
				sharepointFileEntry, olderVersion));
	}

}