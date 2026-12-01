resource "aws_cloudwatch_event_bus" "activityual" {
  name = "activityual-event-bus"
}

resource "aws_iam_role" "lambda_exec" {
  name = "activityual-lambda-exec-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Action = "sts:AssumeRole"
      Effect = "Allow"
      Principal = {
        Service = "lambda.amazonaws.com"
      }
    }]
  })
}

resource "aws_iam_policy" "lambda_policy" {
  name = "activityual-lambda-policy"

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Action = ["logs:CreateLogGroup", "logs:CreateLogStream", "logs:PutLogEvents"]
        Resource = "arn:aws:logs:*:*:*"
      },
      {
        Effect = "Allow"
        Action = ["dynamodb:PutItem", "dynamodb:GetItem", "dynamodb:UpdateItem", "dynamodb:Query"]
        Resource = [aws_dynamodb_table.analytics.arn, aws_dynamodb_table.recommendations.arn]
      }
    ]
  })
}

resource "aws_iam_role_policy_attachment" "lambda_attach" {
  role       = aws_iam_role.lambda_exec.name
  policy_arn = aws_iam_policy.lambda_policy.arn
}

resource "aws_security_group" "lambda_sg" {
  name        = "activityual-lambda-sg"
  description = "Security group for analytics Lambda"
  vpc_id      = aws_vpc.main.id

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
}

resource "null_resource" "analytics_package" {
  triggers = {
    pom   = filesha256("${path.module}/../../services/analytics-service/pom.xml")
    source = filesha256("${path.module}/../../services/analytics-service/src/main/java/com/activityual/analytics/lambda/AnalyticsLambdaHandler.java")
  }

  provisioner "local-exec" {
    working_dir = "${path.module}/../../services/analytics-service"
    command     = "chmod +x mvnw; ./mvnw clean package -DskipTests"
  }
}

locals {
  analytics_lambda_jar = "${path.module}/../../services/analytics-service/target/analytics-service-0.0.1-SNAPSHOT.jar"
}

resource "aws_lambda_function" "analytics_processor" {
  function_name    = "activityual-analytics-processor"
  role             = aws_iam_role.lambda_exec.arn
  handler          = "com.activityual.analytics.lambda.AnalyticsLambdaHandler::handleRequest"
  runtime          = "java21"
  timeout          = 30
  memory_size      = 512
  filename         = local.analytics_lambda_jar
  source_code_hash = fileexists(local.analytics_lambda_jar) ? filebase64sha256(local.analytics_lambda_jar) : null

  environment {
    variables = {
      AWS_REGION                     = var.aws_region
      DYNAMODB_ANALYTICS_TABLE       = aws_dynamodb_table.analytics.name
      DYNAMODB_RECOMMENDATIONS_TABLE = aws_dynamodb_table.recommendations.name
      RECOMMENDATION_SYNC_ENDPOINT   = "http://${aws_lb.alb.dns_name}/api/recommendations/sync"
    }
  }

  depends_on = [null_resource.analytics_package]
}

resource "aws_cloudwatch_event_rule" "activity_completed_rule" {
  name           = "activityual-activity-completed-rule"
  event_bus_name = aws_cloudwatch_event_bus.activityual.name

  event_pattern = jsonencode({
    source      = ["com.activityual.tracking"]
    detail-type = ["ActivityCompleted"]
  })
}

resource "aws_cloudwatch_event_target" "lambda_target" {
  rule           = aws_cloudwatch_event_rule.activity_completed_rule.name
  event_bus_name = aws_cloudwatch_event_bus.activityual.name
  arn            = aws_lambda_function.analytics_processor.arn
}

resource "aws_lambda_permission" "allow_eventbridge" {
  statement_id  = "AllowExecutionFromEventBridge"
  action        = "lambda:InvokeFunction"
  function_name = aws_lambda_function.analytics_processor.function_name
  principal     = "events.amazonaws.com"
  source_arn    = aws_cloudwatch_event_rule.activity_completed_rule.arn
}
