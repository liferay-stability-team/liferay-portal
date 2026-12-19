/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.web.internal.layout.display.page.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.info.item.ClassPKInfoItemIdentifier;
import com.liferay.info.item.ERCInfoItemIdentifier;
import com.liferay.info.item.InfoItemIdentifier;
import com.liferay.info.item.InfoItemReference;
import com.liferay.knowledge.base.constants.KBFolderConstants;
import com.liferay.knowledge.base.model.KBArticle;
import com.liferay.knowledge.base.model.KBFolder;
import com.liferay.knowledge.base.service.KBArticleLocalService;
import com.liferay.layout.display.page.LayoutDisplayPageObjectProvider;
import com.liferay.layout.display.page.LayoutDisplayPageProvider;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Date;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Roberto Díaz
 */
@RunWith(Arquillian.class)
public class KBArticleLayoutDisplayPageProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testGetLayoutDisplayPageObjectProvider() throws Exception {
		KBArticle kbArticle = _kbArticleLocalService.addKBArticle(
			null, TestPropsValues.getUserId(),
			_classNameLocalService.getClassNameId(KBFolder.class),
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), null, StringUtil.randomString(),
			StringUtil.randomString(), null, null, new Date(), null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		LayoutDisplayPageObjectProvider layoutDisplayPageObjectProvider =
			_layoutDisplayPageProvider.getLayoutDisplayPageObjectProvider(
				kbArticle.getGroupId(),
				new InfoItemReference(
					KBArticle.class.getName(),
					new ERCInfoItemIdentifier(
						kbArticle.getExternalReferenceCode())));

		Assert.assertEquals(
			kbArticle, layoutDisplayPageObjectProvider.getDisplayObject());

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		Group companyGroup = company.getGroup();

		layoutDisplayPageObjectProvider =
			_layoutDisplayPageProvider.getLayoutDisplayPageObjectProvider(
				companyGroup.getGroupId(),
				new InfoItemReference(
					KBArticle.class.getName(),
					new ERCInfoItemIdentifier(
						kbArticle.getExternalReferenceCode(),
						_group.getExternalReferenceCode())));

		Assert.assertEquals(
			kbArticle, layoutDisplayPageObjectProvider.getDisplayObject());

		layoutDisplayPageObjectProvider =
			_layoutDisplayPageProvider.getLayoutDisplayPageObjectProvider(
				companyGroup.getGroupId(),
				new InfoItemReference(
					KBArticle.class.getName(),
					new ERCInfoItemIdentifier(
						kbArticle.getExternalReferenceCode())));

		Assert.assertNull(layoutDisplayPageObjectProvider);

		Assert.assertNull(
			_layoutDisplayPageProvider.getLayoutDisplayPageObjectProvider(
				_group.getGroupId(), StringPool.BLANK));

		_testGetLayoutDisplayPageObjectProviderWithUnapprovedKBArticle();
	}

	private KBArticle _addKBArticle(int workflowAction) throws Exception {
		return _kbArticleLocalService.addKBArticle(
			null, TestPropsValues.getUserId(),
			_classNameLocalService.getClassNameId(KBFolder.class),
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), null, StringUtil.randomString(),
			StringUtil.randomString(), null, null, new Date(), null, null, null,
			_getServiceContext(workflowAction));
	}

	private KBArticle _getDisplayObject(InfoItemIdentifier infoItemIdentifier) {
		LayoutDisplayPageObjectProvider<KBArticle>
			layoutDisplayPageObjectProvider =
				_layoutDisplayPageProvider.getLayoutDisplayPageObjectProvider(
					_group.getGroupId(),
					new InfoItemReference(
						KBArticle.class.getName(), infoItemIdentifier));

		if (layoutDisplayPageObjectProvider == null) {
			return null;
		}

		return layoutDisplayPageObjectProvider.getDisplayObject();
	}

	private KBArticle _getDisplayObjectByURLTitle(KBArticle kbArticle) {
		LayoutDisplayPageObjectProvider<KBArticle>
			layoutDisplayPageObjectProvider =
				_layoutDisplayPageProvider.getLayoutDisplayPageObjectProvider(
					kbArticle.getGroupId(), kbArticle.getUrlTitle());

		if (layoutDisplayPageObjectProvider == null) {
			return null;
		}

		return layoutDisplayPageObjectProvider.getDisplayObject();
	}

	private ServiceContext _getServiceContext(int workflowAction)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setWorkflowAction(workflowAction);

		return serviceContext;
	}

	private void _testGetLayoutDisplayPageObjectProviderWithUnapprovedKBArticle()
		throws Exception {

		KBArticle approvedKBArticle = _addKBArticle(
			WorkflowConstants.ACTION_PUBLISH);

		KBArticle draftKBArticle = _addKBArticle(
			WorkflowConstants.ACTION_SAVE_DRAFT);

		Assert.assertTrue(draftKBArticle.isDraft());

		KBArticle publishedKBArticle = _addKBArticle(
			WorkflowConstants.ACTION_PUBLISH);

		KBArticle draftVersionKBArticle = _updateKBArticle(
			publishedKBArticle, WorkflowConstants.ACTION_SAVE_DRAFT);

		Assert.assertTrue(draftVersionKBArticle.isDraft());

		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(),
			_group.getGroupId(), KBArticle.class.getName(), 0, 0,
			"Single Approver@1");

		KBArticle kbArticle = _addKBArticle(WorkflowConstants.ACTION_PUBLISH);

		KBArticle deniedKBArticle = _kbArticleLocalService.updateStatus(
			TestPropsValues.getUserId(), kbArticle.getResourcePrimKey(),
			WorkflowConstants.STATUS_DENIED,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		KBArticle pendingKBArticle = _addKBArticle(
			WorkflowConstants.ACTION_PUBLISH);

		Assert.assertTrue(pendingKBArticle.isPending());

		KBArticle pendingVersionKBArticle = _updateKBArticle(
			approvedKBArticle, WorkflowConstants.ACTION_PUBLISH);

		Assert.assertTrue(pendingVersionKBArticle.isPending());

		Assert.assertEquals(
			pendingVersionKBArticle,
			_getDisplayObject(
				new ClassPKInfoItemIdentifier(
					approvedKBArticle.getResourcePrimKey())));
		Assert.assertEquals(
			pendingVersionKBArticle,
			_getDisplayObject(
				new ERCInfoItemIdentifier(
					approvedKBArticle.getExternalReferenceCode())));

		Assert.assertEquals(
			deniedKBArticle,
			_getDisplayObject(
				new ClassPKInfoItemIdentifier(
					deniedKBArticle.getKbArticleId())));
		Assert.assertNull(
			_getDisplayObject(
				new ClassPKInfoItemIdentifier(
					draftKBArticle.getKbArticleId())));
		Assert.assertNull(
			_getDisplayObject(
				new ERCInfoItemIdentifier(
					draftKBArticle.getExternalReferenceCode())));
		Assert.assertNull(_getDisplayObjectByURLTitle(draftKBArticle));
		Assert.assertEquals(
			publishedKBArticle,
			_getDisplayObject(
				new ClassPKInfoItemIdentifier(
					draftVersionKBArticle.getKbArticleId())));
		Assert.assertEquals(
			pendingKBArticle,
			_getDisplayObject(
				new ClassPKInfoItemIdentifier(
					pendingKBArticle.getKbArticleId())));
		Assert.assertEquals(
			pendingKBArticle, _getDisplayObjectByURLTitle(pendingKBArticle));
		Assert.assertEquals(
			publishedKBArticle,
			_getDisplayObject(
				new ClassPKInfoItemIdentifier(
					publishedKBArticle.getResourcePrimKey())));

		_reviewerUser = UserTestUtil.addGroupUser(
			_group, RoleConstants.SITE_CONTENT_REVIEWER);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_reviewerUser)) {

			Assert.assertNull(
				_getDisplayObject(
					new ClassPKInfoItemIdentifier(
						deniedKBArticle.getKbArticleId())));
			Assert.assertEquals(
				pendingKBArticle,
				_getDisplayObject(
					new ClassPKInfoItemIdentifier(
						pendingKBArticle.getKbArticleId())));
			Assert.assertEquals(
				pendingKBArticle,
				_getDisplayObjectByURLTitle(pendingKBArticle));
		}

		_user = UserTestUtil.addUser(_group.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertEquals(
				approvedKBArticle,
				_getDisplayObject(
					new ClassPKInfoItemIdentifier(
						approvedKBArticle.getResourcePrimKey())));
			Assert.assertEquals(
				approvedKBArticle,
				_getDisplayObject(
					new ERCInfoItemIdentifier(
						approvedKBArticle.getExternalReferenceCode())));
			Assert.assertNull(
				_getDisplayObject(
					new ClassPKInfoItemIdentifier(
						deniedKBArticle.getKbArticleId())));
			Assert.assertNull(
				_getDisplayObject(
					new ClassPKInfoItemIdentifier(
						draftKBArticle.getKbArticleId())));
			Assert.assertNull(
				_getDisplayObject(
					new ERCInfoItemIdentifier(
						draftKBArticle.getExternalReferenceCode())));
			Assert.assertNull(_getDisplayObjectByURLTitle(draftKBArticle));
			Assert.assertEquals(
				publishedKBArticle,
				_getDisplayObject(
					new ClassPKInfoItemIdentifier(
						draftVersionKBArticle.getKbArticleId())));
			Assert.assertNull(
				_getDisplayObject(
					new ClassPKInfoItemIdentifier(
						pendingKBArticle.getKbArticleId())));
			Assert.assertNull(_getDisplayObjectByURLTitle(pendingKBArticle));
			Assert.assertEquals(
				approvedKBArticle,
				_getDisplayObject(
					new ClassPKInfoItemIdentifier(
						pendingVersionKBArticle.getKbArticleId())));
			Assert.assertEquals(
				publishedKBArticle,
				_getDisplayObject(
					new ClassPKInfoItemIdentifier(
						publishedKBArticle.getResourcePrimKey())));
		}
	}

	private KBArticle _updateKBArticle(KBArticle kbArticle, int workflowAction)
		throws Exception {

		return _kbArticleLocalService.updateKBArticle(
			TestPropsValues.getUserId(), kbArticle.getResourcePrimKey(),
			StringUtil.randomString(), StringUtil.randomString(),
			StringUtil.randomString(), null, null, new Date(), null, null, null,
			null, _getServiceContext(workflowAction));
	}

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private KBArticleLocalService _kbArticleLocalService;

	@Inject(
		filter = "component.name=com.liferay.knowledge.base.web.internal.layout.display.page.KBArticleLayoutDisplayPageProvider"
	)
	private LayoutDisplayPageProvider<KBArticle> _layoutDisplayPageProvider;

	@DeleteAfterTestRun
	private User _reviewerUser;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

}