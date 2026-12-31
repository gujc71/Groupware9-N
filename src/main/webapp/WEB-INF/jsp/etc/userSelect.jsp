<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<script nonce="${cspNonce}">
var selectedNode = null;

fn_ready(function(){
	fn_createTree("#tree", <c:out value="${treeStr}" escapeXml="false"/>, deptTreeInUserActivate);
	fn_userComplete("#searchKeyword", function(user) { fn_selectUser(user.userno, user.usernm); });
});

function fn_search() {
	if ( ! checkInputValue("#searchKeyword", "<s:message code="common.keyword"/>")) return false;
	
    fn_get("userSelectList", { searchKeyword : fn_el("#searchKeyword").value }).then(function(result){
    			fn_html("#userlist", result);
		}    		
    );
}
</script>    

        <div class="modal-dialog">
            <div class="modal-content">
                <div class="modal-header">
                    <h4 class="modal-title" id="myModalLabel"><s:message code="menu.user"/></h4>
	                <div class="modalSearch">
	                   	<div class="input-group custom-search-form">
                        	<input class="form-control" type="text" id="searchKeyword" name="searchKeyword" data-onenter="fn_search()">
                            	<button class="btn btn-light" data-onclick="fn_search()"><svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#search"/></svg></button>
                       	</div>
					</div>                    
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
                </div>
                <div class="modal-body" id="myModalBody">
		            <!-- /.row -->
		            <div class="row">
		            	<div class="col-sm-5" >
			            	<div class="card" >
			            		<div class="card-header">
			                            <s:message code="common.deptList"/>
			                    </div>
			                    <div class="maxHeight400">
							    	<div id="tree">
									</div>
								</div>
							</div>
		                </div> 
		            	<div class="col-sm-7" >
			            	<div class="card" >
			            		<div class="card-header">
			            			<s:message code="common.userList"/>
			                    </div>
			                    <div class="card-body maxHeight400" id="userlist">
							    </div>    
							</div>
						</div>	
		            </div>
            		<!-- /.row -->

				</div>
            </div>
            <!-- /.modal-content -->
        </div>
        <!-- /.modal-dialog -->