<%@ page language="java" contentType="text/html; charset=UTF-8"	pageEncoding="UTF-8"%>
<%@ taglib prefix="c"  uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<script nonce="${cspNonce}">
var selectedNode = null;

fn_ready(function(){
	fn_createTree("#deptTree", <c:out value="${treeStr}" escapeXml="false"/>, deptTreeActivate);
});


</script>    
    	<div class="modal-dialog modal-sm" role="document"> 
    		<div class="modal-content"> 
    			<div class="modal-header"> 
    				<h4 class="modal-title" id="mySmallModalLabel"><s:message code="common.deptList"/></h4> 
    				<button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
    			</div> 
    			<div class="modal-body">
		            <!-- /.row -->
		            <div class="row">
		            	<div class="col-xl-12" >
			            	<div class="card maxHeight400" >
							    	<div id="deptTree">
									</div>
							</div>
		                </div> 
		            </div>
		            <!-- /.row -->
		
    			</div>
    		</div> 
    	</div> 
