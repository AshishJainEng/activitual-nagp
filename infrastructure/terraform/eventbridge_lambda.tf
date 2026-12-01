resource "aws_cloudwatch_event_bus" "activityual" {
  name = "activityual-events"
}

resource "aws_iam_role" "lambda_exec" {
  name = "activityual-lambda-exec-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Action = "sts:AssumeRole"
        Effect = "Allow"
        Principal = {
          Service = "lambda.amazonaws.com"
        }
      }
    ]
  })
}

resource "aws_iam_policy" "lambda_policy" {
  name = "activityual-lambda-policy"

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Action = [
          "logs:CreateLogGroup",
          "logs:CreateLogStream",
          "logs:PutLogEvents"
        ]
        Resource = "arn:aws:logs:*:*:*"
      },
      {
        Effect = "Allow"
        Action = [
          "dynamodb:PutItem",
          "dynamodb:GetItem",
          "dynamodb:UpdateItem",
          "dynamodb:Query"
        ]
        Resource = [
          aws_dynamodb_table.analytics.arn,
          aws_dynamodb_table.recommendations.arn
        ]
      },
      {
        Effect = "Allow"
        Action = [
          "ec2:CreateNetworkInterface",
          "ec2:DescribeNetworkInterfaces",
          "ec2:DeleteNetworkInterface"
        ]
        Resource = "*"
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
  description = "Security group for analytics compute lambda"
  vpc_id      = aws_vpc.main.id

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
}

resource "aws_lambda_function" "analytics_processor" {
  function_name    = "activityual-analytics-processor"
  role             = aws_iam_role.lambda_exec.arn
  handler          = "com.activityual.lambda.AnalyticsLambdaHandler::handleRequest"
  runtime          = "java21"
  timeout          = 30
  memory_size      = 512
  filename         = "${path.module}/../../services/analytics-lambda/target/analytics-lambda-1.0.0.jar"
  source_code_hash = fileexists("${path.module}/../../services/analytics-lambda/target/analytics-lambda-1.0.0.jar") ? filebase64sha256("${path.module}/../../services/analytics-lambda/target/analytics-lambda-1.0.0.jar") : null

  vpc_config {
    subnet_ids         = aws_subnet.private_app[*].id
    security_group_ids = [aws_security_group.lambda_sg.id]
  }

  environment {
    variables = {
      AWS_REGION                    = var.aws_region
      DYNAMODB_ANALYTICS_TABLE      = aws_dynamodb_table.analytics.name
      DYNAMODB_RECOMMENDATIONS_TABLE = aws_dynamodb_table.recommendations.name
      DB_URL                        = "jdbc:mysql://${aws_db_instance.tracking.endpoint}/activityual_tracking?useSSL=true&serverTimezone=UTC"
      DB_USERNAME                   = var.db_username
      DB_PASSWORD                   = var.db_password
    }
  }
}

resource "aws_cloudwatch_event_rule" "activity_completed_rule" {
  name           = "activityual-activity-completed-rule"
  event_bus_name = aws_cloudwatch_event_bus.activityual.name

  event_pattern = jsonencode({
    source      = ["activityual.tracking"]
    detail-type = ["ActivityCompleted", "ActivityLogged"]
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
