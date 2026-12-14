/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.knowledge.base.constants.KBActionKeys;
import com.liferay.knowledge.base.constants.KBArticleConstants;
import com.liferay.knowledge.base.constants.KBConstants;
import com.liferay.knowledge.base.model.KBArticle;
import com.liferay.knowledge.base.model.KBComment;
import com.liferay.knowledge.base.service.KBCommentLocalService;
import com.liferay.knowledge.base.service.KBCommentService;
import com.liferay.knowledge.base.test.util.KBTestUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.List;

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
public class KBCommentServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group1 = GroupTestUtil.addGroup();
		_group2 = GroupTestUtil.addGroup();

		_user = UserTestUtil.addUser(_group1.getGroupId());

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_SITE);

		RoleTestUtil.addResourcePermission(
			_role, KBConstants.RESOURCE_NAME_ADMIN,
			ResourceConstants.SCOPE_GROUP, String.valueOf(_group1.getGroupId()),
			KBActionKeys.VIEW_SUGGESTIONS);

		_userGroupRoleLocalService.addUserGroupRoles(
			_user.getUserId(), _group1.getGroupId(),
			new long[] {_role.getRoleId()});
	}

	@Test
	@TestInfo("LPD-115722")
	public void testDeleteKBComment() throws Exception {
		Group group = GroupTestUtil.addGroup();

		User user1 = UserTestUtil.addUser(group.getGroupId());

		KBArticle kbArticle = KBTestUtil.addKBArticle(group.getGroupId());

		KBComment kbComment = _kbCommentLocalService.addKBComment(
			user1.getUserId(), PortalUtil.getClassNameId(KBArticle.class),
			kbArticle.getResourcePrimKey(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		User user2 = UserTestUtil.addUser();

		KBComment user2KBComment = _kbCommentLocalService.createKBComment(
			kbComment.getKbCommentId());

		user2KBComment.setUserId(user2.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2)) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _kbCommentService.deleteKBComment(user2KBComment));
		}

		Assert.assertNotNull(
			_kbCommentLocalService.fetchKBComment(kbComment.getKbCommentId()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1)) {

			_kbCommentService.deleteKBComment(kbComment);
		}

		Assert.assertNull(
			_kbCommentLocalService.fetchKBComment(kbComment.getKbCommentId()));
	}

	@Test
	@TestInfo("LPD-118958")
	public void testGetKBComments() throws Exception {
		_testGetKBComments();
		_testGetKBCommentsWithKBArticleFromDifferentGroup();
		_testGetKBCommentsWithKBArticleFromDifferentGroupAndUpdatePermission();
	}

	@Test
	@TestInfo("LPD-118958")
	public void testGetKBCommentsCount() throws Exception {
		_testGetKBCommentsCount();
		_testGetKBCommentsCountWithKBArticleFromDifferentGroup();
	}

	private KBComment _addKBComment(Group group) throws Exception {
		KBArticle kbArticle = KBTestUtil.addKBArticle(group.getGroupId());

		return _kbCommentLocalService.addKBComment(
			TestPropsValues.getUserId(),
			PortalUtil.getClassNameId(KBArticle.class),
			kbArticle.getResourcePrimKey(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private void _testGetKBComments() throws Exception {
		KBComment kbComment = _addKBComment(_group1);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			List<KBComment> kbComments = _kbCommentService.getKBComments(
				_group1.getGroupId(), KBArticleConstants.getClassName(),
				kbComment.getClassPK(), kbComment.getStatus(),
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			Assert.assertEquals(kbComment, kbComments.get(0));
			Assert.assertEquals(kbComments.toString(), 1, kbComments.size());
		}
	}

	private void _testGetKBCommentsCount() throws Exception {
		KBComment kbComment = _addKBComment(_group1);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertEquals(
				1,
				_kbCommentService.getKBCommentsCount(
					_group1.getGroupId(), KBArticleConstants.getClassName(),
					kbComment.getClassPK()));
		}
	}

	private void _testGetKBCommentsCountWithKBArticleFromDifferentGroup()
		throws Exception {

		KBComment kbComment = _addKBComment(_group2);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertEquals(
				0,
				_kbCommentService.getKBCommentsCount(
					_group1.getGroupId(), KBArticleConstants.getClassName(),
					kbComment.getClassPK()));
		}
	}

	private void _testGetKBCommentsWithKBArticleFromDifferentGroup()
		throws Exception {

		KBComment kbComment = _addKBComment(_group2);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			List<KBComment> kbComments = _kbCommentService.getKBComments(
				_group1.getGroupId(), KBArticleConstants.getClassName(),
				kbComment.getClassPK(), kbComment.getStatus(),
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			Assert.assertTrue(kbComments.toString(), kbComments.isEmpty());
		}
	}

	private void _testGetKBCommentsWithKBArticleFromDifferentGroupAndUpdatePermission()
		throws Exception {

		KBComment kbComment = _addKBComment(_group2);

		_regularRole = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			_regularRole.getCompanyId(), KBArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(kbComment.getClassPK()), _regularRole.getRoleId(),
			new String[] {KBActionKeys.UPDATE});

		_userLocalService.addRoleUser(_regularRole.getRoleId(), _user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			List<KBComment> kbComments = _kbCommentService.getKBComments(
				_group1.getGroupId(), KBArticleConstants.getClassName(),
				kbComment.getClassPK(), kbComment.getStatus(),
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			Assert.assertEquals(kbComment, kbComments.get(0));
			Assert.assertEquals(kbComments.toString(), 1, kbComments.size());
		}
	}

	@DeleteAfterTestRun
	private Group _group1;

	@DeleteAfterTestRun
	private Group _group2;

	@Inject
	private KBCommentLocalService _kbCommentLocalService;

	@Inject
	private KBCommentService _kbCommentService;

	@DeleteAfterTestRun
	private Role _regularRole;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@DeleteAfterTestRun
	private Role _role;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}