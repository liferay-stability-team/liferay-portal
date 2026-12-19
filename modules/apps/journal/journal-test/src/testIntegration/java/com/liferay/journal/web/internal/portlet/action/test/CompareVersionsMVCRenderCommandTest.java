/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletException;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Sai Tejesh
 */
@RunWith(Arquillian.class)
public class CompareVersionsMVCRenderCommandTest {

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
	public void testRender() throws Exception {
		String content = RandomTestUtil.randomString();
		String draftContent = RandomTestUtil.randomString();

		JournalArticle journalArticle = _addArticle(
			content, draftContent, _group);

		_assertDiffHTMLResults(
			draftContent, journalArticle, "1.0",
			String.valueOf(journalArticle.getVersion()));
		_assertDiffHTMLResults(
			draftContent, journalArticle, StringPool.BLANK, StringPool.BLANK);

		JournalArticle otherGroupJournalArticle = _addArticle(
			content, draftContent, _otherGroup);

		_assertPrincipalException(
			otherGroupJournalArticle, "1.0",
			String.valueOf(otherGroupJournalArticle.getVersion()));
		_assertPrincipalException(
			otherGroupJournalArticle, StringPool.BLANK, StringPool.BLANK);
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

	private void _assertDiffHTMLResults(
			String draftContent, JournalArticle journalArticle,
			String sourceVersion, String targetVersion)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_render(journalArticle, sourceVersion, targetVersion);

		String diffHTMLResults =
			(String)mockLiferayPortletRenderRequest.getAttribute(
				WebKeys.DIFF_HTML_RESULTS);

		Assert.assertTrue(diffHTMLResults.contains(draftContent));
	}

	private void _assertPrincipalException(
			JournalArticle journalArticle, String sourceVersion,
			String targetVersion)
		throws Exception {

		try {
			_render(journalArticle, sourceVersion, targetVersion);

			Assert.fail();
		}
		catch (PortletException portletException) {
			Assert.assertTrue(
				portletException.getCause() instanceof PrincipalException);
		}
	}

	private ThemeDisplay _getThemeDisplay(
			MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest,
			MockLiferayPortletRenderResponse mockLiferayPortletRenderResponse,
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
			mockLiferayPortletRenderRequest.getHttpServletRequest());
		themeDisplay.setResponse(
			mockLiferayPortletRenderResponse.getHttpServletResponse());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setTimeZone(_user.getTimeZone());
		themeDisplay.setUser(_user);

		return themeDisplay;
	}

	private MockLiferayPortletRenderRequest _render(
			JournalArticle journalArticle, String sourceVersion,
			String targetVersion)
		throws Exception {

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionChecker permissionChecker =
				PermissionCheckerFactoryUtil.create(_user);

			PermissionThreadLocal.setPermissionChecker(permissionChecker);

			MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
				new MockLiferayPortletRenderRequest();
			MockLiferayPortletRenderResponse mockLiferayPortletRenderResponse =
				new MockLiferayPortletRenderResponse();

			mockLiferayPortletRenderRequest.setAttribute(
				WebKeys.THEME_DISPLAY,
				_getThemeDisplay(
					mockLiferayPortletRenderRequest,
					mockLiferayPortletRenderResponse, permissionChecker));

			mockLiferayPortletRenderRequest.setParameter(
				"articleId", journalArticle.getArticleId());
			mockLiferayPortletRenderRequest.setParameter(
				"groupId", String.valueOf(journalArticle.getGroupId()));
			mockLiferayPortletRenderRequest.setParameter(
				"languageId", LocaleUtil.toLanguageId(LocaleUtil.US));
			mockLiferayPortletRenderRequest.setParameter(
				"sourceVersion", sourceVersion);
			mockLiferayPortletRenderRequest.setParameter(
				"targetVersion", targetVersion);

			Assert.assertEquals(
				"/compare_versions.jsp",
				_mvcRenderCommand.render(
					mockLiferayPortletRenderRequest,
					mockLiferayPortletRenderResponse));

			return mockLiferayPortletRenderRequest;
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

	@Inject(
		filter = "mvc.command.name=/journal/compare_versions",
		type = MVCRenderCommand.class
	)
	private MVCRenderCommand _mvcRenderCommand;

	@DeleteAfterTestRun
	private Group _otherGroup;

	@DeleteAfterTestRun
	private User _user;

}