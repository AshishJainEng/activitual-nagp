resource "aws_db_subnet_group" "main" {
  name       = "activityual-db-subnet-group"
  subnet_ids = aws_subnet.private_data[*].id
}

resource "aws_db_instance" "auth" {
  identifier              = "activityual-auth-db"
  engine                  = "mysql"
  engine_version          = "8.0"
  instance_class          = "db.t3.micro"
  allocated_storage       = 20
  storage_encrypted       = true
  db_name                 = "activityual_auth"
  username                = var.db_username
  password                = var.db_password
  db_subnet_group_name    = aws_db_subnet_group.main.name
  vpc_security_group_ids  = [aws_security_group.rds.id]
  skip_final_snapshot     = false
  final_snapshot_identifier = "activityual-auth-final-snapshot"
  multi_az                = true
  backup_retention_period = 7
  deletion_protection     = true
}

resource "aws_db_instance" "activity" {
  identifier              = "activityual-activity-db"
  engine                  = "mysql"
  engine_version          = "8.0"
  instance_class          = "db.t3.micro"
  allocated_storage       = 20
  storage_encrypted       = true
  db_name                 = "activityual_activity"
  username                = var.db_username
  password                = var.db_password
  db_subnet_group_name    = aws_db_subnet_group.main.name
  vpc_security_group_ids  = [aws_security_group.rds.id]
  skip_final_snapshot     = false
  final_snapshot_identifier = "activityual-activity-final-snapshot"
  multi_az                = true
  backup_retention_period = 7
  deletion_protection     = true
}

resource "aws_db_instance" "tracking" {
  identifier              = "activityual-tracking-db"
  engine                  = "mysql"
  engine_version          = "8.0"
  instance_class          = "db.t3.micro"
  allocated_storage       = 20
  storage_encrypted       = true
  db_name                 = "activityual_tracking"
  username                = var.db_username
  password                = var.db_password
  db_subnet_group_name    = aws_db_subnet_group.main.name
  vpc_security_group_ids  = [aws_security_group.rds.id]
  skip_final_snapshot     = false
  final_snapshot_identifier = "activityual-tracking-final-snapshot"
  multi_az                = true
  backup_retention_period = 7
  deletion_protection     = true
}

resource "aws_dynamodb_table" "analytics" {
  name         = "activityual-analytics"
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "userId"
  range_key    = "activityId"
  attribute {
    name = "userId"
    type = "S"
  }
  attribute {
    name = "activityId"
    type = "S"
  }
  point_in_time_recovery {
    enabled = true
  }
}

resource "aws_dynamodb_table" "recommendations" {
  name         = "activityual-recommendations"
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "userId"
  range_key    = "activityId"
  attribute {
    name = "userId"
    type = "S"
  }
  attribute {
    name = "activityId"
    type = "S"
  }
  point_in_time_recovery {
    enabled = true
  }
}
