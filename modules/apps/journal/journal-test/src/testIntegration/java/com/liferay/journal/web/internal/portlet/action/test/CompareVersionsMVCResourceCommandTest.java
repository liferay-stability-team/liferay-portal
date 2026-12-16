/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.constants.JournalPortletKeys;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.PortletConfigFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Sai Tejesh
 */
@RunWith(Arquillian.class)
public class CompareVersionsMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
		_otherGroup = GroupTestUtil.addGroup();

		_user = UserTestUtil.addGroupAdminUser(_group);
	}

	@Test
	public void testServeResource() throws Exception {
		String content = RandomTestUtil.randomString();
		String draftContent = RandomTestUtil.randomString();

		String responseContent = _serveResource(
			_addArticle(content, draftContent, _group));

		Assert.assertTrue(responseContent.contains(draftContent));

		Assert.assertEquals(
			StringBundler.concat(
				"<div class=\"alert alert-info\">",
				_language.get(
					LocaleUtil.US, "these-versions-are-not-comparable"),
				"</div>"),
			_serveResource(_addArticle(content, draftContent, _otherGroup)));
	}

	private JournalArticle _addArticle(
			String content, String draftContent, Group group)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAddGuestPermissions(false);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			group.getGroupId(), JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			content, LocaleUtil.US, false, true, serviceContext);

		return JournalTestUtil.updateArticle(
			journalArticle, RandomTestUtil.randomString(),
			StringUtil.replace(
				journalArticle.getContent(), content, draftContent),
			true, false, serviceContext);
	}

	private ThemeDisplay _getThemeDisplay(
			MockLiferayResourceRequest mockLiferayResourceRequest,
			MockLiferayResourceResponse mockLiferayResourceResponse,
			PermissionChecker permissionChecker)
		throws Exception {

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));
		themeDisplay.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.US));

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		themeDisplay.setLayout(layout);
		themeDisplay.setLayoutSet(layout.getLayoutSet());

		themeDisplay.setLocale(LocaleUtil.US);
		themeDisplay.setPermissionChecker(permissionChecker);
		themeDisplay.setRealUser(_user);
		themeDisplay.setRequest(
			mockLiferayResourceRequest.getHttpServletRequest());
		themeDisplay.setResponse(
			mockLiferayResourceResponse.getHttpServletResponse());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setTimeZone(_user.getTimeZone());
		themeDisplay.setUser(_user);

		return themeDisplay;
	}

	private String _serveResource(JournalArticle journalArticle)
		throws Exception {

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionChecker permissionChecker =
				PermissionCheckerFactoryUtil.create(_user);

			PermissionThreadLocal.setPermissionChecker(permissionChecker);

			MockLiferayResourceRequest mockLiferayResourceRequest =
				new MockLiferayResourceRequest();
			MockLiferayResourceResponse mockLiferayResourceResponse =
				new MockLiferayResourceResponse();

			mockLiferayResourceRequest.setAttribute(
				JavaConstants.JAKARTA_PORTLET_CONFIG,
				PortletConfigFactoryUtil.create(
					_portletLocalService.getPortletById(
						JournalPortletKeys.JOURNAL),
					null));
			mockLiferayResourceRequest.setAttribute(
				WebKeys.THEME_DISPLAY,
				_getThemeDisplay(
					mockLiferayResourceRequest, mockLiferayResourceResponse,
					permissionChecker));
			mockLiferayResourceRequest.setParameter(
				"articleId", journalArticle.getArticleId());
			mockLiferayResourceRequest.setParameter(
				"filterSourceVersion", "1.0");
			mockLiferayResourceRequest.setParameter(
				"filterTargetVersion",
				String.valueOf(journalArticle.getVersion()));
			mockLiferayResourceRequest.setParameter(
				"groupId", String.valueOf(journalArticle.getGroupId()));
			mockLiferayResourceRequest.setParameter(
				"languageId", LocaleUtil.toLanguageId(LocaleUtil.US));

			_mvcResourceCommand.serveResource(
				mockLiferayResourceRequest, mockLiferayResourceResponse);

			MockHttpServletResponse mockHttpServletResponse =
				(MockHttpServletResponse)
					mockLiferayResourceResponse.getHttpServletResponse();

			return mockHttpServletResponse.getContentAsString();
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private Language _language;

	@Inject(
		filter = "mvc.command.name=/journal/compare_versions",
		type = MVCResourceCommand.class
	)
	private MVCResourceCommand _mvcResourceCommand;

	@DeleteAfterTestRun
	private Group _otherGroup;

	@Inject
	private PortletLocalService _portletLocalService;

	@DeleteAfterTestRun
	private User _user;

}