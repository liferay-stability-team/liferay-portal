/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.LiferayWindowState;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.portlet.PortletURLFactory;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.osgi.web.portlet.container.test.util.PortletContainerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portlet.test.MockLiferayPortletContext;

import jakarta.portlet.Portlet;
import jakarta.portlet.PortletPreferences;
import jakarta.portlet.PortletRequest;
import jakarta.portlet.RenderRequest;

import java.util.Dictionary;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class JournalContentDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_company = _companyLocalService.getCompany(_group.getCompanyId());
		_journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);
		_layout = LayoutTestUtil.addTypePortletLayout(_group.getGroupId());
	}

	@Test
	public void testGetArticle() throws Exception {
		_testGetArticleWithArticleId();
		_testGetArticleWithArticleInDepotEntry();
		_testGetArticleWithArticleResourcePrimKey();
		_testGetArticleWithExternalReferenceCode();
		_testGetArticleWithoutParameters();
		_testGetArticleWithoutView();
	}

	@Test
	public void testGetArticleGroupId() throws Exception {
		_testGetArticleGroupIdFromRenderParameter();
		_testGetArticleGroupIdFromPortletPreferencesRenderParameter();
	}

	@Test
	public void testGetSelectedArticle() throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest();

		PortletPreferences jxPortletPreferences =
			PortletPreferencesFactoryUtil.getPortletSetup(
				_layout,
				JournalContentPortletKeys.JOURNAL_CONTENT + "_INSTANCE_" +
					RandomTestUtil.randomString(),
				null);

		JournalArticle journalArticle1 = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		jxPortletPreferences.setValue(
			"articleExternalReferenceCode",
			journalArticle1.getExternalReferenceCode());

		mockLiferayPortletRenderRequest.setPreferences(jxPortletPreferences);

		JournalArticle selectedJournalArticle = _getSelectedArticle(
			mockLiferayPortletRenderRequest);

		Assert.assertNotNull(selectedJournalArticle);
		Assert.assertEquals(
			journalArticle1.getArticleId(),
			selectedJournalArticle.getArticleId());

		Group companyGroup = _company.getGroup();

		JournalArticle journalArticle2 = JournalTestUtil.addArticle(
			companyGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		jxPortletPreferences.setValue(
			"articleExternalReferenceCode",
			journalArticle2.getExternalReferenceCode());

		jxPortletPreferences.setValue(
			"groupExternalReferenceCode",
			companyGroup.getExternalReferenceCode());

		selectedJournalArticle = _getSelectedArticle(
			mockLiferayPortletRenderRequest);

		Assert.assertNotNull(selectedJournalArticle);
		Assert.assertEquals(
			journalArticle2.getArticleId(),
			selectedJournalArticle.getArticleId());
	}

	@Test
	@TestInfo("LPD-115170")
	public void testIsEnabledConversion() throws Exception {
		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.document.library.document.conversion." +
						"internal.configuration.OpenOfficeConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"serverEnabled", true
					).build())) {

			Assert.assertTrue(_isEnabledConversion("doc"));
			Assert.assertTrue(_isEnabledConversion("odt"));
			Assert.assertTrue(_isEnabledConversion("pdf"));
			Assert.assertTrue(_isEnabledConversion("txt"));
		}

		Assert.assertFalse(_isEnabledConversion("doc"));
		Assert.assertFalse(_isEnabledConversion("odt"));
		Assert.assertFalse(_isEnabledConversion("pdf"));
		Assert.assertFalse(_isEnabledConversion("txt"));
	}

	private JournalArticle _getArticle(
			Map<String, String> parameters, User user)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest();

		ThemeDisplay themeDisplay =
			(ThemeDisplay)mockLiferayPortletRenderRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setUser(user);

		parameters.forEach(mockLiferayPortletRenderRequest::setParameter);

		return _getArticle(mockLiferayPortletRenderRequest);
	}

	private JournalArticle _getArticle(RenderRequest renderRequest)
		throws Exception {

		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		mvcPortlet.render(
			renderRequest, new MockLiferayPortletRenderResponse());

		return ReflectionTestUtil.invoke(
			renderRequest.getAttribute("JOURNAL_CONTENT_DISPLAY_CONTEXT#"),
			"getArticle", new Class<?>[0]);
	}

	private long _getArticleGroupIdFromJournalContentDisplayContext(
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest) {

		Object journalContentDisplayContext =
			mockLiferayPortletRenderRequest.getAttribute(
				"JOURNAL_CONTENT_DISPLAY_CONTEXT#");

		return ReflectionTestUtil.invoke(
			journalContentDisplayContext, "getArticleGroupId", new Class<?>[0]);
	}

	private MockLiferayPortletRenderRequest
			_getMockLiferayPortletRenderRequest()
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		String path = "/view.jsp";

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX + path,
			new MockLiferayPortletContext(path));

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));

		themeDisplay.setLayout(_layout);
		themeDisplay.setLayoutSet(_layout.getLayoutSet());

		themeDisplay.setLocale(LocaleUtil.getDefault());

		User user = UserTestUtil.getAdminUser(_group.getCompanyId());

		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setRealUser(user);

		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setUser(user);

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletRenderRequest.setParameter("mvcPath", path);

		return mockLiferayPortletRenderRequest;
	}

	private JournalArticle _getSelectedArticle(RenderRequest renderRequest)
		throws Exception {

		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		mvcPortlet.render(
			renderRequest, new MockLiferayPortletRenderResponse());

		return ReflectionTestUtil.invoke(
			renderRequest.getAttribute("JOURNAL_CONTENT_DISPLAY_CONTEXT#"),
			"getSelectedArticle", new Class<?>[0]);
	}

	private boolean _isEnabledConversion(String extension) throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest();

		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		mvcPortlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return ReflectionTestUtil.invoke(
			mockLiferayPortletRenderRequest.getAttribute(
				"JOURNAL_CONTENT_DISPLAY_CONTEXT#"),
			"isEnabledConversion", new Class<?>[] {String.class}, extension);
	}

	private void _testGetArticleGroupIdFromPortletPreferencesRenderParameter()
		throws Exception {

		Group childGroup = GroupTestUtil.addGroup(_group.getGroupId());

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.journal.content.web.internal.configuration." +
						"JournalContentPortletInstanceConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"companyId", String.valueOf(childGroup.getCompanyId())
					).put(
						"groupId", String.valueOf(childGroup.getGroupId())
					).build())) {

			MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

			MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
				_getMockLiferayPortletRenderRequest();

			mvcPortlet.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse());

			Assert.assertEquals(
				_getArticleGroupIdFromJournalContentDisplayContext(
					mockLiferayPortletRenderRequest),
				childGroup.getGroupId());
		}

		GroupLocalServiceUtil.deleteGroup(childGroup);
	}

	private void _testGetArticleGroupIdFromRenderParameter() throws Exception {
		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter(
			"groupId", String.valueOf(_group.getGroupId()));

		mvcPortlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		Assert.assertEquals(
			_getArticleGroupIdFromJournalContentDisplayContext(
				mockLiferayPortletRenderRequest),
			_group.getGroupId());
	}

	private void _testGetArticleWithArticleId() throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter(
			"articleId", String.valueOf(_journalArticle.getArticleId()));

		Assert.assertEquals(
			_journalArticle, _getArticle(mockLiferayPortletRenderRequest));
	}

	private void _testGetArticleWithArticleInDepotEntry() throws Exception {
		_depotEntry = _depotEntryLocalService.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());

		User guestUser = _userLocalService.getGuestUser(_group.getCompanyId());

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_depotEntry.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Map<String, String> parameters = HashMapBuilder.put(
			"articleResourcePrimKey",
			String.valueOf(journalArticle.getResourcePrimKey())
		).build();

		Assert.assertNull(_getArticle(parameters, guestUser));

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			_depotEntry.getDepotEntryId(), _group.getGroupId());

		Assert.assertEquals(journalArticle, _getArticle(parameters, guestUser));
	}

	private void _testGetArticleWithArticleResourcePrimKey() throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter(
			"articleResourcePrimKey",
			String.valueOf(_journalArticle.getResourcePrimKey()));

		Assert.assertEquals(
			_journalArticle, _getArticle(mockLiferayPortletRenderRequest));
	}

	private void _testGetArticleWithExternalReferenceCode() throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter(
			"articleExternalReferenceCode",
			_journalArticle.getExternalReferenceCode());
		mockLiferayPortletRenderRequest.setParameter(
			"goupId", String.valueOf(_group.getGroupId()));

		Assert.assertEquals(
			_journalArticle, _getArticle(mockLiferayPortletRenderRequest));
	}

	private void _testGetArticleWithoutParameters() throws Exception {
		Assert.assertNull(_getArticle(_getMockLiferayPortletRenderRequest()));
	}

	private void _testGetArticleWithoutView() throws Exception {
		User guestUser = _userLocalService.getGuestUser(_group.getCompanyId());

		Assert.assertEquals(
			_journalArticle,
			_getArticle(
				HashMapBuilder.put(
					"articleResourcePrimKey",
					String.valueOf(_journalArticle.getResourcePrimKey())
				).build(),
				guestUser));

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, serviceContext);

		Assert.assertNull(
			_getArticle(
				HashMapBuilder.put(
					"articleResourcePrimKey",
					String.valueOf(journalArticle.getResourcePrimKey())
				).build(),
				guestUser));

		_privateGroup = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_SITE_PRIVATE);

		journalArticle = JournalTestUtil.addArticle(
			_privateGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Map<String, String> articleResourcePrimKeyParameters =
			HashMapBuilder.put(
				"articleResourcePrimKey",
				String.valueOf(journalArticle.getResourcePrimKey())
			).build();

		Assert.assertNull(
			_getArticle(articleResourcePrimKeyParameters, guestUser));

		Assert.assertNull(
			_getArticle(
				HashMapBuilder.put(
					"articleExternalReferenceCode",
					journalArticle.getExternalReferenceCode()
				).put(
					"groupId", String.valueOf(_privateGroup.getGroupId())
				).build(),
				guestUser));
		Assert.assertNull(
			_getArticle(
				HashMapBuilder.put(
					"articleId", journalArticle.getArticleId()
				).put(
					"groupId", String.valueOf(_privateGroup.getGroupId())
				).build(),
				guestUser));
		Assert.assertNull(
			_getArticle(
				HashMapBuilder.put(
					"articleResourcePrimKey", "-1"
				).put(
					"previewClassNameId",
					String.valueOf(_portal.getClassNameId(JournalArticle.class))
				).put(
					"previewClassPK",
					String.valueOf(journalArticle.getResourcePrimKey())
				).build(),
				guestUser));

		_testGetArticleWithoutViewWithConfiguredArticle(
			HashMapDictionaryBuilder.<String, Object>put(
				"articleExternalReferenceCode",
				journalArticle.getExternalReferenceCode()
			).put(
				"groupExternalReferenceCode",
				_privateGroup.getExternalReferenceCode()
			).build(),
			journalArticle, articleResourcePrimKeyParameters, guestUser);
		_testGetArticleWithoutViewWithConfiguredArticle(
			HashMapDictionaryBuilder.<String, Object>put(
				"articleId", journalArticle.getArticleId()
			).put(
				"groupId", String.valueOf(_privateGroup.getGroupId())
			).build(),
			journalArticle, articleResourcePrimKeyParameters, guestUser);

		_testGetArticleWithoutViewWithMVCPath(
			journalArticle, "/journal_article_resources.jsp");
		_testGetArticleWithoutViewWithMVCPath(
			journalArticle, "/journal_template_resources.jsp");

		_user = UserTestUtil.addUser();

		_userLocalService.addGroupUser(_privateGroup.getGroupId(), _user);

		Assert.assertEquals(
			journalArticle,
			_getArticle(articleResourcePrimKeyParameters, _user));
	}

	private void _testGetArticleWithoutViewWithConfiguredArticle(
			Dictionary<String, Object> dictionary,
			JournalArticle journalArticle, Map<String, String> parameters,
			User user)
		throws Exception {

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.journal.content.web.internal.configuration." +
						"JournalContentPortletInstanceConfiguration",
					dictionary)) {

			Assert.assertEquals(journalArticle, _getArticle(parameters, user));
		}
	}

	private void _testGetArticleWithoutViewWithMVCPath(
			JournalArticle journalArticle, String mvcPath)
		throws Exception {

		String portletId = LayoutTestUtil.addPortletToLayout(
			_layout, JournalContentPortletKeys.JOURNAL_CONTENT);

		PortletContainerTestUtil.Response response =
			PortletContainerTestUtil.request(
				PortletURLBuilder.create(
					_portletURLFactory.create(
						PortletContainerTestUtil.getHttpServletRequest(
							_group, _layout),
						portletId, _layout.getPlid(),
						PortletRequest.RENDER_PHASE)
				).setMVCPath(
					mvcPath
				).setParameter(
					"articleResourcePrimKey",
					journalArticle.getResourcePrimKey()
				).setWindowState(
					LiferayWindowState.EXCLUSIVE
				).buildString());

		String body = response.getBody();

		Assert.assertEquals(body, 200, response.getCode());

		Assert.assertFalse(body.contains("is temporarily unavailable"));
		Assert.assertFalse(body.contains("card"));
	}

	private Company _company;

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private DepotEntry _depotEntry;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@DeleteAfterTestRun
	private JournalArticle _journalArticle;

	private Layout _layout;

	@Inject
	private Portal _portal;

	@Inject(
		filter = "component.name=com.liferay.journal.content.web.internal.portlet.JournalContentPortlet"
	)
	private Portlet _portlet;

	@Inject
	private PortletURLFactory _portletURLFactory;

	@DeleteAfterTestRun
	private Group _privateGroup;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}