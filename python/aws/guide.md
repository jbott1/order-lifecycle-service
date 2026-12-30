# Running the searches on AWS

**This is optional, and it can cost money.** Do it only after steps 1 to 6 pass on your computer.

Kafka and the consumer stay on your computer. AWS runs the two tables and the web API. A hosted Kafka is left out because it is billed for every hour it exists, even when nothing uses it.

## What it can cost

| Part | Free allowance | Used here |
| --- | --- | --- |
| [DynamoDB](https://aws.amazon.com/dynamodb/pricing/provisioned) | 25 read units, 25 write units and 25 GB a month, in each region | 20, 20 and almost no storage |
| [Lambda](https://aws.amazon.com/free/serverless) | 1 million requests and 400,000 GB-seconds a month | A few hundred requests |
| [Budget alert](https://aws.amazon.com/aws-cost-management/aws-budgets/pricing) | Free | Two alerts |
| Logs, and storage for the uploaded code | Check your account | A few megabytes |

A short demo should cost nothing, or a few cents. These allowances are shared with everything else in your account, and AWS can change them. Check the linked pages before you deploy.

Know which kind of account you have:

- **New to AWS:** choose the [free plan](https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/free-tier.html). It cannot charge you until you upgrade. It ends after six months, or sooner if its credits run out.
- **Any earlier AWS account:** you are not eligible for the free plan. Use beyond the free allowances is charged to your card.

A budget alert sends an email. It does not stop spending.

## Write the two missing parts

Edit `template.yaml`, then run `uv run python -m pytest tests/test_7_aws.py`.

1. **`Policies`: what the function may do.** Write one policy statement. List the DynamoDB actions that your two searches and `history` call. The function never writes, so it should not be able to. An index has its own name, which is the table's name followed by `/index/` and the index name. Look up `!GetAtt` and `!Sub`.
2. **`FunctionUrlConfig`: who may call it.** A web address that anyone can call lets a stranger use up your free allowance. Look up the two values of `AuthType`.

## Deploy

You need the [AWS CLI](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html), signed in to your account, and the [SAM CLI](https://docs.aws.amazon.com/serverless-application-model/latest/developerguide/install-sam-cli.html). Do not use the root user's access keys, and never put a key in this repository.

Run these in the `python` folder.

1. Package the code for Lambda:

   ```
   uv pip install --target aws/build --python-platform aarch64-manylinux_2_28 --python-version 3.13 --only-binary :all: --no-binary order-history .
   ```

2. Deploy. Use your own email address. SAM lists what it will create and waits for your yes.

   ```
   sam deploy --template-file aws/template.yaml --stack-name order-history --region us-east-1 --resolve-s3 --capabilities CAPABILITY_IAM --confirm-changeset --parameter-overrides AlertEmail=you@example.com
   ```

3. Load the sample orders into AWS from your computer:

   ```powershell
   $env:ORDER_HISTORY_DATABASE = "aws"
   $env:AWS_DEFAULT_REGION = "us-east-1"
   uv run python -m order_history load sample-changes.jsonl
   Remove-Item Env:ORDER_HISTORY_DATABASE
   ```

4. Find the function URL in the Lambda console, under **Configuration**, then **Function URL**. Call it with a signed request:

   ```
   uvx awscurl --service lambda --region us-east-1 "https://YOUR-URL/orders/to-reconcile"
   ```

   `order-006` should come back. Open the same address in a browser, and AWS should refuse it.

## Keep the evidence, then remove everything

Record a short screen capture of the signed request, the refused one and the two tables. Hide your account number. Then:

```
sam delete --stack-name order-history --region us-east-1
```

SAM keeps its upload bucket in a separate stack named `aws-sam-cli-managed-default`. Empty the bucket and delete that stack in the console if you do not use SAM for anything else. Check the billing page the next day.
