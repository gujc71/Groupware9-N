<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<script nonce="${cspNonce}">
var selectedNode = null;

fn_ready(function(){
	fn_createTree("#multiSelectDeptTree", <c:out value="${treeStr}" escapeXml="false"/>, deptTreeInUsersActivate);
	fn_userComplete("#multiSelectKeyword", function(user) {
		fn_val("#multiSelectKeyword", "");
		fn_addUser(user.userno, user.usernm, user.deptnm, user.userpos);
	});
});

function fn_setUsers(usernos, usernms) {
	const nos = usernos.split(",");
	const nms = usernms.split(",");
	for (const i in nos) {
		addRow(nos[i], nms[i]);
	}
}

function fn_searchUserList() {
	if ( ! checkInputValue("#multiSelectKeyword", "<s:message code="common.keyword"/>")) return false;
	
    fn_get("userMultiSelectList", { searchKeyword : fn_el("#multiSelectKeyword").value }).then(function(result){
    			fn_html("#userMultiSelectList", result);
		}    		
    );
}
function fn_addUser(userno, usernm, deptnm) {
    
    const chk = document.getElementById("tr"+userno);
    if (chk) {
    	fn_alert("<s:message code="msg.err.existUser"/>");
    	return;
    }
    
	addRow(userno, usernm);
}
// 목록(선택한 부서 또는 검색 결과)의 사용자를 모두 추가. 이미 선택한 사용자는 건너뛴다
function fn_addUsersAll() {
	const users = fn_els("#userMultiSelectList a[data-no]");
	if (!users.length) {
		fn_alert(fn_t("추가할 사용자가 없습니다. 부서를 선택해 주세요."));
		return;
	}
	users.forEach(function(user) {
		if (!document.getElementById("tr"+user.dataset.no)) addRow(user.dataset.no, user.dataset.nm);
	});
}
function addRow(userno, usernm) {
	const tr = fn_el("#seletedUsers > tbody").insertRow();
	tr.id = "tr"+userno;
	tr.insertCell().textContent = usernm;
	const remove = fn_new("<a href='#'><i class='fa fa-xmark fa-fw'></i></a>");
	remove.addEventListener("click", function(e){ e.preventDefault(); fn_userDelete(userno); });
	tr.insertCell().append(remove);
}
function fn_userDelete(userno) {
	document.getElementById("tr"+userno).remove();
}

function fn_closeUsers() {
	let usernos="", usernms="";
	fn_els("#seletedUsers > tbody > tr").forEach(function(tr) {
		usernos += tr.id.replace("tr","") + ",";
		usernms += tr.cells[0].textContent + ",";
	});
	if (usernos.length>0) {
		usernos = usernos.substring(0, usernos.length-1);
		usernms = usernms.substring(0, usernms.length-1);
	}
	fn_selectUsers(usernos, usernms)
}

</script>    

	  	<div class="modal-dialog modal-lg" role="document">
		    <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title" id="myModalLabel"><s:message code="menu.user"/></h4>
	                <div class="modalSearch">
		                   	<div class="input-group custom-search-form">
	                        	<input class="form-control" type="text" id="multiSelectKeyword" name="multiSelectKeyword" data-onenter="fn_searchUserList()">
	                            	<button class="btn btn-light" data-onclick="fn_searchUserList()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#search"/></svg></button>
	                       	</div>
					</div>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                
                <div class="modal-body">
		            <!-- /.row -->
		            <div class="row" style="--bs-gutter-x:6px">
		            	<div class="col-lg-4" >
			            	<div class="card" >
			            		<div class="card-header">
			                            <s:message code="common.deptList"/>
			                    </div>
			                    <div class="maxHeight400">
							    	<div id="multiSelectDeptTree">
									</div>
								</div>
							</div>
		                </div> 
		            	<div class="col-lg-4" >
			            	<div class="card" >
			            		<div class="card-header d-flex justify-content-between align-items-center">
			            			<s:message code="common.userList"/>
			            			<button type="button" class="btn btn-sm btn-outline-primary py-0" data-onclick="fn_addUsersAll()" title="${t['목록의 사용자를 모두 추가']}"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#plus"/></svg> ${t['전체 추가']}</button>
			                    </div>
			                    <div class="card-body p-0 maxHeight400" id="userMultiSelectList">
							    </div>    
							</div>
						</div>	
		            	<div class="col-lg-4" >
			            	<div class="card" >
			            		<div class="card-header">
			            			<s:message code="common.selectedUser"/>
			                    </div>
			                    <div class="card-body p-0 maxHeight400">
									 <table  id="seletedUsers" class="table mb-0 table-striped table-bordered table-hover">
										<colgroup>
											<col width='80%' />
											<col width='10%' />
										</colgroup>
										<tbody>
										</tbody>
									</table>
							    </div>    
							</div>
						</div>	
		            </div>
            		<!-- /.row -->                
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-primary" data-onclick="fn_closeUsers()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#check"/></svg> <s:message code="common.btnOK"/></button>
                    <button type="button" class="btn btn-light" data-bs-dismiss="modal" id="close"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#close"/></svg> <s:message code="common.btnClose"/></button>
                </div>
		    </div>
	  	</div>