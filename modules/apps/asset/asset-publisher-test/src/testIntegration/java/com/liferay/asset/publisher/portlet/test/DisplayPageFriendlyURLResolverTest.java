/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.publisher.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.exception.NoSuchArticleException;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalServiceUtil;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.NoSuchLayoutException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.LayoutTypePortletConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil;
import com.liferay.portal.kernel.service.ResourcePermissionLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListMergeable;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.webdav.methods.Method;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Tests whether the friendly URL resolves for existent, nonexistent or expired
 * web content articles in the Asset Publisher.
 *
 * @author Eduardo García
 * @author Roberto Díaz
 */
@RunWith(Arquillian.class)
public class DisplayPageFriendlyURLResolverTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		UserTestUtil.setUser(TestPropsValues.getUser());

		_group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		LayoutLocalServiceUtil.addLayout(
			null, TestPropsValues.getUserId(), _group.getGroupId(), false,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID, "Home", StringPool.BLANK,
			StringPool.BLANK, LayoutConstants.TYPE_PORTLET, false,
			StringPool.BLANK, serviceContext);

		Layout layout = LayoutLocalServiceUtil.addLayout(
			null, TestPropsValues.getUserId(), _group.getGroupId(), false,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			"Test " + RandomTestUtil.nextInt(), StringPool.BLANK,
			StringPool.BLANK, LayoutConstants.TYPE_PORTLET, false,
			StringPool.BLANK, serviceContext);

		LayoutTypePortlet layoutTypePortlet =
			(LayoutTypePortlet)layout.getLayoutType();

		String portletId = layoutTypePortlet.addPortletId(
			TestPropsValues.getUserId(),
			AssetPublisherPortletKeys.ASSET_PUBLISHER, "column-1", 0);

		layoutTypePortlet.setTypeSettingsProperty(
			LayoutTypePortletConstants.DEFAULT_ASSET_PUBLISHER_PORTLET_ID,
			portletId);

		layout = LayoutLocalServiceUtil.updateTypeSettings(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			layout.getTypeSettings());

		Map<Locale, String> titleMap = HashMapBuilder.put(
			LocaleUtil.US, "Test Journal Article"
		).build();

		_article = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT, titleMap, titleMap,
			HashMapBuilder.put(
				LocaleUtil.US, "This test content is in English."
			).build(),
			layout.getUuid(), LocaleUtil.US, null, false, false,
			serviceContext);
	}

	@Test
	public void testJournalArticleFriendlyURL() throws Exception {
		Assert.assertNotNull(
			PortalUtil.getActualURL(
				_group.getGroupId(), false, Portal.PATH_MAIN,
				"/-/test-journal-article", new HashMap<>(),
				_getRequestContext()));
	}

	@Test
	public void testJournalArticleFriendlyURLWithDraftArticle()
		throws Exception {

		JournalTestUtil.updateArticle(
			_article, "Draft Journal Article", _article.getContent(), true,
			false, ServiceContextTestUtil.getServiceContext());

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(
				"/-/draft-journal-article/1.1", new HashMap<>(),
				TestPropsValues.getUser());

		ListMergeable<String> titleListMergeable =
			(ListMergeable<String>)mockHttpServletRequest.getAttribute(
				WebKeys.PAGE_TITLE);

		Assert.assertEquals(
			"Draft Journal Article",
			titleListMergeable.mergeToString(StringPool.BLANK));

		mockHttpServletRequest = _getMockHttpServletRequest(
			"/-/draft-journal-article/1.1", new HashMap<>(),
			UserLocalServiceUtil.getGuestUser(_group.getCompanyId()));

		Assert.assertNull(
			mockHttpServletRequest.getAttribute(WebKeys.PAGE_DESCRIPTION));
		Assert.assertNull(
			mockHttpServletRequest.getAttribute(WebKeys.PAGE_TITLE));

		_user = UserTestUtil.addUser();

		mockHttpServletRequest = _getMockHttpServletRequest(
			"/-/draft-journal-article",
			HashMapBuilder.put(
				"version", new String[] {"1.1"}
			).build(),
			_user);

		Assert.assertNull(
			mockHttpServletRequest.getAttribute(WebKeys.PAGE_DESCRIPTION));
		Assert.assertNull(
			mockHttpServletRequest.getAttribute(WebKeys.PAGE_TITLE));
	}

	@Test
	public void testJournalArticleFriendlyURLWithEndingSlash()
		throws Exception {

		Assert.assertNotNull(
			PortalUtil.getActualURL(
				_group.getGroupId(), false, Portal.PATH_MAIN,
				"/-/test-journal-article/", new HashMap<>(),
				_getRequestContext()));
	}

	@Test
	public void testJournalArticleFriendlyURLWithExpiredArticle()
		throws Exception {

		JournalArticleLocalServiceUtil.expireArticle(
			_article.getUserId(), _article.getGroupId(),
			_article.getArticleId(), _article.getUrlTitle(),
			ServiceContextTestUtil.getServiceContext());

		String urlTitle = "/-/test-journal-article";

		try {
			PortalUtil.getActualURL(
				_group.getGroupId(), false, Portal.PATH_MAIN, urlTitle,
				new HashMap<>(), _getRequestContext());

			Assert.fail();
		}
		catch (NoSuchLayoutException noSuchLayoutException) {
			_assertCause(noSuchLayoutException, urlTitle);
		}
	}

	@Test
	public void testJournalArticleFriendlyURLWithNonexistentArticle()
		throws Exception {

		String urlTitle = "/-/nonexistent-test-journal-article";

		try {
			PortalUtil.getActualURL(
				_group.getGroupId(), false, Portal.PATH_MAIN, urlTitle,
				new HashMap<>(), _getRequestContext());

			Assert.fail();
		}
		catch (NoSuchLayoutException noSuchLayoutException) {
			_assertCause(noSuchLayoutException, urlTitle);
		}
	}

	@Test
	public void testJournalArticleFriendlyURLWithTrashedArticle()
		throws Exception {

		JournalArticleLocalServiceUtil.moveArticleToTrash(
			_article.getUserId(), _article);

		String urlTitle = "/-/test-journal-article";

		try {
			PortalUtil.getActualURL(
				_group.getGroupId(), false, Portal.PATH_MAIN, urlTitle,
				new HashMap<>(), _getRequestContext());

			Assert.fail();
		}
		catch (NoSuchLayoutException noSuchLayoutException) {
			_assertCause(noSuchLayoutException, urlTitle);
		}
	}

	@Test
	public void testJournalArticleFriendlyURLWithoutViewPermission()
		throws Exception {

		User guestUser = UserLocalServiceUtil.getGuestUser(
			_group.getCompanyId());

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(
				"/-/test-journal-article", new HashMap<>(), guestUser);

		ListMergeable<String> titleListMergeable =
			(ListMergeable<String>)mockHttpServletRequest.getAttribute(
				WebKeys.PAGE_TITLE);

		Assert.assertEquals(
			"Test Journal Article",
			titleListMergeable.mergeToString(StringPool.BLANK));

		Role role = RoleLocalServiceUtil.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);

		ResourcePermissionLocalServiceUtil.removeResourcePermission(
			_group.getCompanyId(), JournalArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_article.getResourcePrimKey()), role.getRoleId(),
			ActionKeys.VIEW);

		mockHttpServletRequest = _getMockHttpServletRequest(
			"/-/test-journal-article", new HashMap<>(), guestUser);

		Assert.assertNull(
			mockHttpServletRequest.getAttribute(WebKeys.PAGE_DESCRIPTION));
		Assert.assertNull(
			mockHttpServletRequest.getAttribute(WebKeys.PAGE_TITLE));
	}

	private void _assertCause(
		NoSuchLayoutException noSuchLayoutException, String urlTitle) {

		Throwable throwable = noSuchLayoutException.getCause();

		Assert.assertTrue(
			String.valueOf(throwable),
			throwable instanceof NoSuchArticleException);

		urlTitle = urlTitle.substring(
			JournalArticleConstants.CANONICAL_URL_SEPARATOR.length());

		Assert.assertEquals(
			StringBundler.concat(
				"No JournalArticle exists with the key {groupId=",
				_group.getGroupId(), ", urlTitle=", urlTitle, ", status=",
				WorkflowConstants.STATUS_PENDING, "}"),
			throwable.getMessage());
	}

	private MockHttpServletRequest _getMockHttpServletRequest(
			String friendlyURL, Map<String, String[]> params, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(Method.GET, "/");

		mockHttpServletRequest.setAttribute(WebKeys.USER, user);

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), user.getUserId()));

		try {
			PortalUtil.getActualURL(
				_group.getGroupId(), false, Portal.PATH_MAIN, friendlyURL,
				params,
				Collections.singletonMap("request", mockHttpServletRequest));
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		return mockHttpServletRequest;
	}

	private Map<String, Object> _getRequestContext() {
		return Collections.singletonMap(
			"request", new MockHttpServletRequest(Method.GET, "/"));
	}

	private JournalArticle _article;

	@DeleteAfterTestRun
	private Group _group;

	@DeleteAfterTestRun
	private User _user;

}