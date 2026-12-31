<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="s" uri="http://www.springframework.org/tags"%>

<!DOCTYPE html>
<html>

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="description" content="">
    <meta name="author" content="">
    <title><c:out value="${ui.name}"><s:message code="common.pageTitle"/></c:out></title>

    <link href="${asset['css/sb-admin/bootstrap.min.css']}" rel="stylesheet">
    <link href="${asset['css/fontawesome/css/all.min.css']}" rel="stylesheet">
    
<style type="text/css">
.error-template{
	padding: 40px 15px;
	text-align:center;
}
.error-template .btn{
	margin-top: 20px;
}
</style>
</head>

<body>

<div class="container">
	<div class="row">
        <div class="col-lg-12">
            <div class="error-template">
                <h1>
                     Internal Server Error</h1>
                <div class="error-details">
                    The server encountered an internal error or misconfiguration and was unable to complete your request.<br/>
					Please contact the server administrator.
                </div>
                <div >
                    <a href="index" class="btn btn-light btn-lg">
						<svg class="icon" width="1em" height="1em" aria-hidden="true"><use href="css/icons.svg#home"/></svg> Take Me Home </a>
                </div>
            </div>
        </div>
    </div>
</div>


</body>

</html>
